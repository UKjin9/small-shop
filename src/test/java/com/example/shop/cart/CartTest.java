package com.example.shop.cart;

import com.example.shop.ShopIntegrationTest;
import com.example.shop.common.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CartTest extends ShopIntegrationTest {
    @Test
    void productAndCartResponseFieldsStayCompatible() throws Exception {
        var strict = org.springframework.test.json.JsonCompareMode.STRICT;
        mvc.perform(get("/api/products").session(session)).andExpect(content().json("""
                [{"productId":1,"productName":"keyboard","price":1000,"stock":3}]
                """, strict));
        mvc.perform(get("/api/products/1").session(session)).andExpect(content().json("""
                {"productName":"keyboard","description":"","price":1000,"stock":3}
                """, strict));
        carts.add(1L, 1, 2);
        mvc.perform(get("/api/cart").session(session)).andExpect(content().json("""
                {"items":[{"cartId":1,"productId":1,"productName":"keyboard",
                           "price":1000,"stock":3,"quantity":2}],"total":2000}
                """, strict));
    }

    @Test
    void otherBuyerCannotChangeCart() throws Exception {
        carts.add(1L, 1, 1);
        long id = carts.getCart(1L).getItems().getFirst().getCartId();
        db.update("INSERT INTO members(login_id,password,name,email,role) VALUES ('other','unused','O','o@example.org','BUYER')");
        session = loginAs(3L, "other", "BUYER");
        mvc.perform(json(put("/api/cart/items/{id}/quantity", id), "{\"quantity\":2}").session(session))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/cart/items/{id}", id).session(session).header("X-Requested-With","small-shop"))
                .andExpect(status().isNoContent());
        assertEquals(1, carts.getCart(1L).getItems().getFirst().getQuantity());
    }

    @Test
    void cartUsesSessionAndChecksStock() throws Exception {
        mvc.perform(json(post("/api/cart/items"), """
                {"loginId":"seller","productId":1,"quantity":1}
                """).session(session)).andExpect(status().isNoContent());
        long id = carts.getCart(1L).getItems().get(0).getCartId();
        for (int i = 0; i < 2; i++) {
            mvc.perform(json(put("/api/cart/items/{id}/quantity", id), "{\"quantity\":3}").session(session))
                    .andExpect(status().isNoContent());
        }
        mvc.perform(get("/api/cart").session(session)).andExpect(jsonPath("$.total").value(3000));
        assertThrows(BusinessException.class, () -> carts.update(1L, id, 4));
        assertThrows(BusinessException.class, () -> carts.add(1L, 1, 1));
        assertEquals(3000, carts.getCart(1L).getTotal());
        mvc.perform(delete("/api/cart/items/{id}", id).session(session).header("X-Requested-With","small-shop"))
                .andExpect(status().isNoContent());
        assertTrue(carts.getCart(1L).getItems().isEmpty());
    }

    @Test
    void requestsRequireLoginAndValidQuantity() throws Exception {
        mvc.perform(get("/api/cart")).andExpect(status().isUnauthorized())
                .andExpect(header().string("Cache-Control", "no-store"));
        mvc.perform(get("/api/seller/products").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/api/orders/cart").session(session)).andExpect(status().isForbidden());
        for (String value : new String[]{"\"bad\"", "1.2", "-1", "0", "null", "2147483648"}) {
            mvc.perform(json(post("/api/cart/items"), "{\"productId\":1,\"quantity\":" + value + "}")
                    .session(session)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isString());
        }
        mvc.perform(json(put("/api/cart/items/1/quantity"), "{\"quantity\":0}").session(session))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isString());
        assertTrue(carts.getCart(1L).getItems().isEmpty());
    }
}
