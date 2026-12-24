package com.example.shop.product.domain;

import lombok.Value;

// MyBatis 상품 조회 결과. API 입력과 출력은 각각 별도 DTO를 사용한다.
@Value
public class Product {
    String productName;
    String description;
    Integer price;
    Integer stock;
}
