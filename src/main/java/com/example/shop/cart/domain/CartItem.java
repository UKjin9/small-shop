package com.example.shop.cart.domain;

import lombok.Value;

@Value
public class CartItem {
    long cartId;
    long productId;
    String productName;
    int price;
    int stock;
    int quantity;

    public long calculateSubtotal() {
        return (long) price * quantity;
    }
}
