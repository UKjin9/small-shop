package com.example.shop.order;

import com.example.shop.order.domain.OrderItem;
import com.example.shop.order.domain.OrderLine;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class OrderItemTest {
    @Test
    void keepsUnitPriceAndMultipliesUsingLong() {
        OrderItem item = OrderItem.of(new OrderLine(5, 2), Integer.MAX_VALUE);
        assertEquals(5, item.getProductId());
        assertEquals(2, item.getQuantity());
        assertEquals(Integer.MAX_VALUE, item.getPrice());
        assertEquals(4294967294L, item.calculateSubtotal());
    }

    @ParameterizedTest
    @CsvSource({"0,1,10", "-1,1,10", "1,0,10", "1,-1,10", "1,1,0", "1,1,-10"})
    void rejectsInvalidItems(long productId, int quantity, int price) {
        var line = new OrderLine(productId, quantity);
        assertThrows(IllegalArgumentException.class, () -> OrderItem.of(line, price));
    }
}
