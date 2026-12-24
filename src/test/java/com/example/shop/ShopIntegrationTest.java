package com.example.shop;

import com.example.shop.cart.service.CartService;
import com.example.shop.common.auth.LoginSession;
import com.example.shop.member.service.MemberService;
import com.example.shop.notification.service.NotificationService;
import com.example.shop.order.service.OrderService;
import com.example.shop.product.dto.req.ProductReqDto;
import com.example.shop.product.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

// 한 연결의 임시 테이블만 사용한다. public 스키마는 검색 경로에서 제외한다.
@SpringBootTest(properties = {
        "spring.datasource.hikari.maximum-pool-size=1",
        "spring.datasource.hikari.connection-init-sql=SET search_path TO pg_temp",
        "spring.mail.username=", "spring.mail.password="
})
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class ShopIntegrationTest {
    @Autowired private LoginSession loginSession;
    @Autowired protected JdbcTemplate db;
    @Autowired protected MemberService members;
    @Autowired protected ProductService products;
    @Autowired protected CartService carts;
    @Autowired protected OrderService orders;
    @Autowired protected NotificationService notices;
    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper jsonMapper;
    protected MockHttpSession session;

    @BeforeAll
    protected void createTables() throws Exception {
        String schema = Files.readString(Path.of("sql/schema.sql"));
        db.execute(schema.replace("CREATE TABLE ", "CREATE TEMP TABLE IF NOT EXISTS "));
    }

    @BeforeEach
    protected void prepare() {
        db.execute("TRUNCATE pg_temp.members RESTART IDENTITY CASCADE");
        db.update("INSERT INTO members(login_id,password,name,email,role) VALUES " +
                "('buyer','unused','B','b@example.org','BUYER'),('seller','unused','S','s@example.org','SELLER')");
        session = loginAs(1L, "buyer", "BUYER");
        product("keyboard", 3);
    }

    protected MockHttpSession loginAs(long memberId, String loginId, String role) {
        var request = new MockHttpServletRequest();
        try {
            loginSession.login(request, new MockHttpServletResponse(), memberId, loginId, role);
            return (MockHttpSession) request.getSession(false);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    protected void product(String name, int stock) {
        products.register(2L, new ProductReqDto(name, "", 1000, stock));
    }

    protected MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON)
                .header("X-Requested-With", "small-shop").content(body);
    }
}
