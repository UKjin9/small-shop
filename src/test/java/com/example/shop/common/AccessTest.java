package com.example.shop.common;

import com.example.shop.ShopIntegrationTest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AccessTest extends ShopIntegrationTest {
    @Test
    void protectedEndpointsReturnJsonAndDoNotCreateAnonymousSessions() throws Exception {
        var result = mvc.perform(get("/api/cart"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.message").isString()).andReturn();
        assertNull(result.getRequest().getSession(false));
        mvc.perform(get("/api/seller/notifications").session(session))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.message").isString());
        mvc.perform(get("/api/unregistered").session(session)).andExpect(status().isForbidden());
    }

    @Test
    void sellerCannotOrderAndBuyerCannotRegisterProducts() throws Exception {
        var seller = loginAs(2L, "seller", "SELLER");
        mvc.perform(json(post("/api/orders/direct"), """
                {"productId":1,"quantity":1}
                """).session(seller)).andExpect(status().isForbidden());
        mvc.perform(json(post("/api/seller/products"), """
                {"productName":"pen","price":100,"stock":1}
                """).session(session)).andExpect(status().isForbidden());
        assertEquals(3, products.findById(1).getStock());
        assertEquals(1, products.findBySeller(2L).size());
    }

    @Test
    void memberIdFromSessionWinsOverBodyAndQueryParameters() throws Exception {
        db.update("UPDATE members SET login_id='renamed' WHERE member_id=1");
        mvc.perform(json(post("/api/cart/items?memberId=2"), """
                {"memberId":2,"productId":1,"quantity":1}
                """).session(session)).andExpect(status().isNoContent());
        assertEquals(1L, db.queryForObject("SELECT member_id FROM carts", Long.class));
        mvc.perform(get("/api/cart?memberId=2").session(session)).andExpect(jsonPath("$.total").value(1000));
    }

    @Test
    void missingChangeHeaderDoesNotMutateCart() throws Exception {
        carts.add(1L, 1, 1);
        mvc.perform(delete("/api/cart/items/1").session(session))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.message").isString());
        assertEquals(1, carts.getCart(1L).getItems().size());
    }

    @Test
    void changedBuyerRoleRollsBackDirectPurchase() throws Exception {
        db.update("UPDATE members SET role='SELLER' WHERE member_id=1");
        mvc.perform(json(post("/api/orders/direct"), """
                {"productId":1,"quantity":1}
                """).session(session))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.message").isString());
        assertEquals(3, products.findById(1).getStock());
        assertEquals(0, db.queryForObject("SELECT count(*) FROM orders", Integer.class));
        assertTrue(notices.recent(2L).isEmpty());
    }
}
