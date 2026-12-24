package com.example.shop.product;

import com.example.shop.ShopIntegrationTest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProductTest extends ShopIntegrationTest {
    @Test
    void invalidProductNumberAndMissingProductAreDifferent() throws Exception {
        mvc.perform(get("/api/products/bad").session(session)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/products/999").session(session)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("상품을 찾을 수 없습니다."));
    }

    @Test
    void productNameLengthUsesTrimmedValue() throws Exception {
        session = loginAs(2L, "seller", "SELLER");
        String body = """
                {"productName":" %s ","price":100,"stock":1}
                """;
        mvc.perform(json(post("/api/seller/products"), body.formatted("a".repeat(100))).session(session))
                .andExpect(status().isCreated());
        assertEquals("a".repeat(100), products.findById(2).getProductName());
        mvc.perform(json(post("/api/seller/products"), body.formatted("a".repeat(101))).session(session))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidProductCannotBeRegistered() throws Exception {
        session = loginAs(2L, "seller", "SELLER");
        for (String body : new String[]{
                "{\"productName\":\"pen\",\"price\":-1,\"stock\":1}",
                "{\"productName\":\"pen\",\"price\":1,\"stock\":1.7}",
                "{\"productName\":\"pen\",\"price\":1}",
                "{\"productName\":\"  \",\"price\":1,\"stock\":0}"}) {
            mvc.perform(json(post("/api/seller/products"), body).session(session))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isString());
        }
        assertEquals(1, products.findBySeller(2L).size());
    }
}
