package com.example.shop.member;

import com.example.shop.ShopIntegrationTest;
import com.example.shop.common.exception.BusinessException;
import com.example.shop.common.exception.ErrorCode;
import com.example.shop.member.dto.req.LoginReqDto;
import com.example.shop.member.dto.req.SignupReqDto;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MemberTest extends ShopIntegrationTest {
    @Test
    void duplicateSignupAndWrongPassword() {
        var form = new SignupReqDto("new", "test", "new", "new@example.org", "BUYER");
        members.signup(form);
        var duplicate = assertThrows(BusinessException.class, () -> members.signup(form));
        assertEquals(ErrorCode.DUPLICATE_MEMBER, duplicate.getCode());
        var wrong = assertThrows(BusinessException.class, () -> members.login(new LoginReqDto("new", "wrong")));
        assertEquals(ErrorCode.INVALID_LOGIN, wrong.getCode());
        assertNotNull(members.login(new LoginReqDto("new", "test")));
    }

    @Test
    void credentialsStayOutOfJsonAndLogs() throws Exception {
        var login = new LoginReqDto("new", "sample-password");
        var signup = new SignupReqDto("new", login.getPassword(), "new", "new@example.org", "BUYER");
        for (Object input : new Object[]{login, signup}) {
            assertFalse(jsonMapper.valueToTree(input).has("password"));
            assertFalse(input.toString().contains(login.getPassword()));
        }
        mvc.perform(json(post("/api/login"), """
                {"loginId":"new"}
                """)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isString());
        mvc.perform(json(post("/api/signup"), """
                {"loginId":"new","password":"test","name":"new","email":"new@example.org"}
                """)).andExpect(status().isBadRequest());
    }

    @Test
    void sessionOnlyUsesServerAttributes() throws Exception {
        var anonymous = mvc.perform(get("/api/session?loginId=buyer&role=BUYER"))
                .andExpect(status().isNoContent()).andReturn();
        assertNull(anonymous.getRequest().getSession(false));
        mvc.perform(get("/api/session?loginId=seller&role=SELLER").session(session))
                .andExpect(status().isOk()).andExpect(content().json("""
                        {"loginId":"buyer","role":"BUYER"}
                        """, org.springframework.test.json.JsonCompareMode.STRICT));
        mvc.perform(get("/api/cart?loginId=buyer")).andExpect(status().isUnauthorized());
    }

    @Test
    void signupLoginAndLogout() throws Exception {
        String signup = """
                {"loginId":"store","password":"test","role":"SELLER","name":"Shop","email":"store@example.org"}
                """;
        mvc.perform(get("/api/session")).andExpect(status().isNoContent());
        mvc.perform(json(post("/api/signup"), signup.replace("store@example.org", "bad..@example.org")))
                .andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/signup"), signup)).andExpect(status().isCreated());
        mvc.perform(json(post("/api/signup"), signup)).andExpect(status().isConflict());
        mvc.perform(json(post("/api/login"), signup.replace("test", "wrong"))).andExpect(status().isUnauthorized());
        var loggedIn = mvc.perform(json(post("/api/login"), signup.replace("SELLER", "BUYER")).session(session))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("SELLER"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn().getRequest().getSession(false);
        assertTrue(session.isInvalid());
        var seller = (MockHttpSession) loggedIn;
        mvc.perform(get("/api/session").session(seller)).andExpect(jsonPath("$.loginId").value("store"));
        mvc.perform(get("/api/products").session(seller)).andExpect(status().isForbidden());
        mvc.perform(json(post("/api/seller/products"), """
                {"productName":"pen","price":1000,"stock":2,"loginId":"seller"}
                """).session(seller)).andExpect(status().isCreated());
        mvc.perform(get("/api/seller/products").session(seller))
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].productName").value("pen"));
        mvc.perform(post("/api/logout").session(seller).header("X-Requested-With", "small-shop"))
                .andExpect(status().isNoContent());
        assertTrue(seller.isInvalid());
    }

    @Test
    void signupRejectsMalformedEmailAddresses() throws Exception {
        String signup = """
                {"loginId":"new","password":"test","role":"BUYER","name":"B","email":"%s"}
                """;
        for (String email : new String[]{"a..b@example.org", "bad@-example.org", ".a@example.org",
                "a@domain..org", "a@example.org.", "a".repeat(65) + "@example.org", "a@example_org"}) {
            mvc.perform(json(post("/api/signup"), signup.formatted(email)))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isString());
        }
        mvc.perform(json(post("/api/signup"), signup.formatted("user+tag@example.org")))
                .andExpect(status().isCreated());
    }

    @Test
    void passwordLengthIsMeasuredInUtf8Bytes() throws Exception {
        String signup = """
                {"loginId":"limit","password":"%s","role":"BUYER","name":"B","email":"limit@example.org"}
                """;
        mvc.perform(json(post("/api/signup"), signup.formatted("한".repeat(25))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("비밀번호는 72바이트 이내로 입력해 주세요."));
        mvc.perform(json(post("/api/signup"), signup.formatted("한".repeat(24)))).andExpect(status().isCreated());
    }
}
