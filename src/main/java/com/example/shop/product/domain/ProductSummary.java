package com.example.shop.product.domain;

import lombok.Value;

@Value
public class ProductSummary {
    long productId;
    String productName;
    int price;
    int stock;
}
