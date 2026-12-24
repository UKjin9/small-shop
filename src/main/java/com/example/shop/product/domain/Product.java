package com.example.shop.product.domain;

import lombok.Value;

// MyBatis가 상품 조회 결과를 담는다. 등록 요청은 ProductController에서 Map으로 받는다.
@Value
public class Product {
    String productName;
    String description;
    Integer price;
    Integer stock;
}
