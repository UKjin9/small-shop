package com.example.shop.order;

import com.example.shop.common.exception.BusinessException;
import com.example.shop.common.exception.ErrorCode;
import com.example.shop.order.service.OrderService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

// 여러 연결이 필요하므로 명시적으로 선택한 테스트 DB에서만 별도 스키마를 만든다.
@EnabledIfEnvironmentVariable(named = "SHOP_TEST_URL", matches = "jdbc:postgresql:.*")
@SpringBootTest(properties = {"spring.mail.username=", "spring.mail.password="})
class OrderConcurrencyTest {
    private static final String SCHEMA = "shop_test_" + UUID.randomUUID().toString().replace("-", "");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> System.getenv("SHOP_TEST_URL"));
        registry.add("spring.datasource.hikari.connection-init-sql", () -> "SET search_path TO " + SCHEMA);
    }

    @Autowired JdbcTemplate db;
    @Autowired TransactionTemplate transaction;
    @Autowired OrderService orders;

    @Test
    void onlyOneOrderForTheSameCart() throws Exception {
        db.execute("CREATE SCHEMA " + SCHEMA);
        try {
            db.execute(Files.readString(Path.of("sql/schema.sql")));
            db.update("""
                    INSERT INTO members(login_id, password, name, email, role) VALUES
                    ('buyer','unused','B','b@example.org','BUYER'),
                    ('seller','unused','S','s@example.org','SELLER')
                    """);
            db.update("INSERT INTO products(seller_id, product_name, price, stock) VALUES (2,'pen',1000,10)");
            db.update("INSERT INTO carts(member_id,product_id,quantity) VALUES (1,1,1)");

            // 재고 행을 잠시 잡아 두면 두 요청이 모두 주문 처리에 진입한 뒤에야 차감이 시작된다.
            try (var pool = Executors.newFixedThreadPool(2)) {
                var results = transaction.execute(status -> {
                    db.queryForObject("SELECT stock FROM products WHERE product_id=1 FOR UPDATE", Integer.class);
                    var first = pool.submit(this::checkout);
                    var second = pool.submit(this::checkout);
                    awaitBothRequests();
                    return List.of(first, second);
                });
                int successes = 0;
                for (var result : results) {
                    if (result.get(10, TimeUnit.SECONDS)) successes++;
                }

                verifyPurchase(successes);
            }
        } finally {
            db.execute("DROP SCHEMA " + SCHEMA + " CASCADE");
        }
    }

    private void verifyPurchase(int successes) {
        assertAll("한 장바구니는 한 번만 주문된다",
                () -> assertEquals(1, successes, "주문 성공 횟수"),
                () -> assertEquals(1, db.queryForObject("SELECT count(*) FROM orders", Integer.class), "주문 건수"),
                () -> assertEquals(9, db.queryForObject("SELECT stock FROM products", Integer.class), "남은 재고"),
                () -> assertEquals(0, db.queryForObject("SELECT count(*) FROM carts", Integer.class), "장바구니"),
                () -> assertEquals(1, db.queryForObject("SELECT count(*) FROM notifications", Integer.class), "판매 알림"));
    }

    private boolean checkout() {
        try {
            orders.buyCart(1L);
            return true;
        } catch (BusinessException e) {
            assertEquals(ErrorCode.EMPTY_CART, e.getCode());
            return false;
        }
    }

    private void awaitBothRequests() {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (System.nanoTime() < deadline) {
            // 두 번째 요청은 첫 요청의 장바구니 잠금이나 재고 잠금 뒤에 대기한다.
            Integer waiting = db.queryForObject("""
                    SELECT count(DISTINCT pid) FROM pg_locks
                    WHERE database = (SELECT oid FROM pg_database WHERE datname = current_database())
                      AND relation IN ('products'::regclass, 'carts'::regclass)
                      AND pid <> pg_backend_pid() AND cardinality(pg_blocking_pids(pid)) > 0
                    """, Integer.class);
            if (waiting == 2) return;
            java.util.concurrent.locks.LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(25));
        }
        throw new AssertionError("동시 요청이 두 건 모두 잠금 대기에 진입하지 못했습니다.");
    }
}
