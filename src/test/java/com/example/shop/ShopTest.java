package com.example.shop;

import com.example.shop.service.cart.CartService;
import com.example.shop.service.member.MemberService;
import com.example.shop.service.notification.NotificationService;
import com.example.shop.service.order.OrderService;
import com.example.shop.service.product.ProductService;
import com.example.shop.common.SessionUtil;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// 한 연결의 임시 테이블만 사용한다. public 스키마는 검색 경로에서 제외한다.
@SpringBootTest(properties = {
        "spring.datasource.hikari.maximum-pool-size=1",
        "spring.datasource.hikari.connection-init-sql=SET search_path TO pg_temp",
        "spring.mail.username=", "spring.mail.password="
})
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ShopTest {
    @Autowired JdbcTemplate db;
    @Autowired MemberService members;
    @Autowired ProductService products;
    @Autowired CartService carts;
    @Autowired OrderService orders;
    @Autowired NotificationService notices;
    @Autowired MockMvc mvc;
    MockHttpSession session;

    @BeforeAll
    void createTables() throws Exception {
        String schema = Files.readString(Path.of("sql/schema.sql"));
        db.execute(schema.replace("CREATE TABLE ", "CREATE TEMP TABLE "));
    }

    @BeforeEach
    void prepare() {
        db.execute("TRUNCATE pg_temp.members RESTART IDENTITY CASCADE");
        db.update("INSERT INTO members(login_id,password,name,email,role) VALUES " +
                "('buyer','unused','B','b@example.org','BUYER'),('seller','unused','S','s@example.org','SELLER')");
        session = new MockHttpSession();
        SessionUtil.login(session, 1L, "buyer", "BUYER");
        product("keyboard", 3);
    }

    void product(String name, int stock) {
        assertNull(products.register("seller", Map.of("productName", name, "price", "1000",
                "stock", String.valueOf(stock), "loginId", "buyer")));
    }

    @Test
    void duplicateSignupAndWrongPassword() {
        var form = Map.of("loginId", "new", "password", "test", "role", "BUYER",
                "email", "new@example.org", "name", "new");
        assertTrue(members.signup(form));
        assertFalse(members.signup(form));
        assertNull(members.login(Map.of("loginId", "new", "password", "wrong")));
        assertNotNull(members.login(form));
    }

    @Test
    void cartUsesSessionAndChecksStock() throws Exception {
        mvc.perform(post("/cart/add").session(session).param("loginId", "seller")
                .param("productId", "1").param("quantity", "1"))
                .andExpect(redirectedUrl("/cart"));
        long id = carts.findAll("buyer").get(0).getCartId();
        assertTrue(carts.update("buyer", id, 3));
        assertFalse(carts.update("buyer", id, 4));
        assertFalse(carts.add("buyer", 1, 1));
        assertEquals(3000, carts.total(carts.findAll("buyer")));
        carts.delete("buyer", id);
        assertTrue(carts.findAll("buyer").isEmpty());
    }

    @Test
    void invalidInputAndAccess() throws Exception {
        mvc.perform(get("/cart")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/seller").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/cart/add").session(session).param("productId", "1").param("quantity", "bad"))
                .andExpect(status().isBadRequest()).andExpect(view().name("invalidInput"));
        mvc.perform(get("/products/detail").session(session).param("id", "bad"))
                .andExpect(status().isBadRequest()).andExpect(view().name("invalidInput"));
    }

    @Test
    void purchaseNotifiesSeller() throws Exception {
        assertTrue(carts.add("buyer", 1, 2));
        for (String path : new String[]{"/products", "/products/detail?id=1", "/cart"}) {
            mvc.perform(get(path).session(session)).andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("keyboard")));
        }
        orders.buyNow(Map.of("loginId", "buyer", "productId", 1L, "quantity", 1));
        assertEquals(1, carts.findAll("buyer").get(0).getQuantity());
        orders.buyCart("buyer");
        assertTrue(carts.findAll("buyer").isEmpty());
        assertEquals(1, products.findById(1).getStock());
        assertEquals(2, notices.recent("seller").size());
        SessionUtil.login(session, 2L, "seller", "SELLER");
        mvc.perform(get("/seller/notifications").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].message").value(org.hamcrest.Matchers.containsString("keyboard")))
                .andExpect(jsonPath("$[0].time").isString());
    }

    @Test
    void secondItemOutOfStockRollsBackFirstItem() {
        product("mouse", 1);
        assertTrue(carts.add("buyer", 1, 2));
        assertTrue(carts.add("buyer", 2, 1));
        db.update("UPDATE pg_temp.products SET stock = 0 WHERE product_id = 2");
        var error = assertThrows(IllegalArgumentException.class, () -> orders.buyCart("buyer"));
        assertTrue(error.getMessage().contains("재고"));
        assertEquals(3, products.findById(1).getStock());
        assertEquals(2, carts.findAll("buyer").size());
        assertEquals(0, db.queryForObject("SELECT count(*) FROM pg_temp.orders", Integer.class));
        assertTrue(notices.recent("seller").isEmpty());
    }
}
