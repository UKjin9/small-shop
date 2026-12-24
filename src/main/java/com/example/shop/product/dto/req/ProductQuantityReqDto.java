package com.example.shop.product.dto.req;

import jakarta.validation.constraints.Positive;
import lombok.Getter;

@Getter
public class ProductQuantityReqDto {
    @Positive(message = "상품 번호는 1 이상이어야 합니다.")
    private long productId;

    @Positive(message = "수량은 1개 이상이어야 합니다.")
    private int quantity;
}
