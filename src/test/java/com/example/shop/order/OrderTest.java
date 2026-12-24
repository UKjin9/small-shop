package com.example.shop.order;

import com.example.shop.ShopIntegrationTest;
import com.example.shop.common.exception.BusinessException;
import com.example.shop.common.exception.ErrorCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class OrderTest extends ShopIntegrationTest {
    @Test
    void purchaseNotifiesSeller() throws Exception {
        carts.add(1L, 1, 2);
        for (String path : new String[]{"/api/products", "/api/products/1", "/api/cart"}) {
            mvc.perform(get(path).session(session)).andExpect(status().isOk())
                    .andExpect(content().string(org.hamcrest.Matchers.containsString("keyboard")));
        }
        mvc.perform(json(post("/api/orders/direct"), "{\"productId\":1,\"quantity\":1}").session(session))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.orderId").isNumber());
        assertEquals(1, carts.getCart(1L).getItems().get(0).getQuantity());
        mvc.perform(json(post("/api/orders/cart"), "{}").session(session))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.orderId").isNumber());
        mvc.perform(json(post("/api/orders/cart"), "{}").session(session)).andExpect(status().isConflict());
        assertTrue(carts.getCart(1L).getItems().isEmpty());
        assertEquals(1, products.findById(1).getStock());
        assertEquals(2, notices.recent(2L).size());
        session = loginAs(2L, "seller", "SELLER");
        mvc.perform(get("/api/seller/notifications").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].message").value(org.hamcrest.Matchers.containsString("keyboard")))
                .andExpect(jsonPath("$[0].time").isString());
    }

    @Test
    void soldOutProductCannotBePurchased() throws Exception {
        db.update("UPDATE pg_temp.products SET stock=0 WHERE product_id=1");
        mvc.perform(json(post("/api/orders/direct"), "{\"productId\":1,\"quantity\":1}").session(session))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("재고")));
        assertEquals(0, db.queryForObject("SELECT count(*) FROM pg_temp.orders", Integer.class));
        assertTrue(notices.recent(2L).isEmpty());
    }

    @Test
    void secondItemOutOfStockRollsBackFirstItem() {
        product("mouse", 1);
        carts.add(1L, 1, 2);
        carts.add(1L, 2, 1);
        db.update("UPDATE pg_temp.products SET stock = 0 WHERE product_id = 2");
        var error = assertThrows(BusinessException.class, () -> orders.buyCart(1L));
        assertEquals(ErrorCode.PRODUCT_UNAVAILABLE, error.getCode());
        assertEquals(3, products.findById(1).getStock());
        assertEquals(2, carts.getCart(1L).getItems().size());
        assertEquals(0, db.queryForObject("SELECT count(*) FROM pg_temp.orders", Integer.class));
        assertTrue(notices.recent(2L).isEmpty());
    }

    @Test
    void checkoutKeepsEachUnitPriceAndQuantity() {
        product("mouse", 7);
        db.update("UPDATE products SET price=3200 WHERE product_id=2");
        carts.add(1L, 2, 3);
        carts.add(1L, 1, 2);
        long id = orders.buyCart(1L);

        assertEquals(11600, db.queryForObject("SELECT total_price FROM orders WHERE order_id=?", Integer.class, id));
        var items = db.queryForList("""
                SELECT product_id, quantity, price FROM order_items
                WHERE order_id=? ORDER BY product_id
                """, id);
        assertEquals(2, items.size());
        assertEquals(java.util.Map.of("product_id", 1L, "quantity", 2, "price", 1000), items.getFirst());
        assertEquals(java.util.Map.of("product_id", 2L, "quantity", 3, "price", 3200), items.getLast());
        assertEquals(1, products.findById(1).getStock());
        assertEquals(4, products.findById(2).getStock());
        assertTrue(carts.getCart(1L).getItems().isEmpty());
        assertEquals(2, notices.recent(2L).size());
    }

    @Test
    void amountAboveDatabaseLimitRollsBackStock() throws Exception {
        db.update("UPDATE products SET price=? WHERE product_id=1", Integer.MAX_VALUE);
        mvc.perform(json(post("/api/orders/direct"), """
                {"productId":1,"quantity":2}
                """).session(session)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("금액")));
        assertEquals(3, products.findById(1).getStock());
        assertEquals(0, db.queryForObject("SELECT count(*) FROM orders", Integer.class));
        assertTrue(notices.recent(2L).isEmpty());
    }

    @Test
    void checkoutOnlyClearsProductsOfTheOrderingBuyer() {
        db.update("""
                INSERT INTO members(login_id,password,name,email,role)
                VALUES ('other','unused','O','o@example.org','BUYER')
                """);
        carts.add(3L, 1, 1);
        carts.add(1L, 1, 2);
        orders.buyCart(1L);

        assertTrue(carts.getCart(1L).getItems().isEmpty());
        assertEquals(1, carts.getCart(3L).getItems().getFirst().getQuantity());
    }

    @Test
    void directPurchaseOnlyRemovesTheMatchingCartItem() {
        product("mouse", 2);
        carts.add(1L, 1, 1);
        carts.add(1L, 2, 1);
        orders.buyNow(1L, 1, 2);
        var cart = carts.getCart(1L);
        assertEquals(1, cart.getItems().size());
        assertEquals(2L, cart.getItems().getFirst().getProductId());
        assertEquals(1, products.findById(1).getStock());
    }

    @Test
    void largeCartStoresAllLinesAcrossBatches() {
        db.update("""
                INSERT INTO products(seller_id, product_name, price, stock)
                SELECT 2, 'pen-' || n, 100, 1 FROM generate_series(1, 1001) n
                """);
        db.update("INSERT INTO carts(member_id, product_id, quantity) SELECT 1, product_id, 1 FROM products WHERE product_id > 1");
        long id = orders.buyCart(1L);
        assertEquals(1001, db.queryForObject("SELECT count(*) FROM order_items WHERE order_id=?", Integer.class, id));
        assertEquals(100100, db.queryForObject("SELECT total_price FROM orders WHERE order_id=?", Integer.class, id));
        assertEquals(1001, db.queryForObject("SELECT count(*) FROM notifications", Integer.class));
        assertTrue(carts.getCart(1L).getItems().isEmpty());
    }
}
