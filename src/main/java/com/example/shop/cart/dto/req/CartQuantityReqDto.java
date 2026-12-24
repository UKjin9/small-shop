package com.example.shop.cart.dto.req;

import jakarta.validation.constraints.Positive;
import lombok.Getter;

@Getter
public class CartQuantityReqDto {
    @Positive(message = "수량은 1개 이상이어야 합니다.")
    private int quantity;
}
