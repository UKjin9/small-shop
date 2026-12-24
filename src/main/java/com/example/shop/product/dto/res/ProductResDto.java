package com.example.shop.product.dto.res;

import com.example.shop.product.domain.Product;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder(access = AccessLevel.PRIVATE)
public class ProductResDto {
    private final String productName;
    private final String description;
    private final Integer price;
    private final Integer stock;

    public static ProductResDto from(Product product) {
        return ProductResDto.builder()
                .productName(product.getProductName())
                .description(product.getDescription())
                .price(product.getPrice())
                .stock(product.getStock())
                .build();
    }
}
