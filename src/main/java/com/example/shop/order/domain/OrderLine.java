package com.example.shop.order.domain;

import lombok.Value;

@Value
public class OrderLine {
    long productId;
    int quantity;
}
