package com.example.shop.product.dto.res;

import com.example.shop.product.domain.ProductSummary;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder(access = AccessLevel.PRIVATE)
public class ProductSummaryResDto {
    private final long productId;
    private final String productName;
    private final int price;
    private final int stock;

    public static ProductSummaryResDto from(ProductSummary product) {
        return ProductSummaryResDto.builder()
                .productId(product.getProductId())
                .productName(product.getProductName())
                .price(product.getPrice())
                .stock(product.getStock())
                .build();
    }
}
