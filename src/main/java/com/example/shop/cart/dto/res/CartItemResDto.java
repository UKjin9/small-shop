package com.example.shop.cart.dto.res;

import com.example.shop.cart.domain.CartItem;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder(access = AccessLevel.PRIVATE)
public class CartItemResDto {
    private final long cartId;
    private final long productId;
    private final String productName;
    private final int price;
    private final int stock;
    private final int quantity;

    public static CartItemResDto from(CartItem item) {
        return CartItemResDto.builder()
                .cartId(item.getCartId())
                .productId(item.getProductId())
                .productName(item.getProductName())
                .price(item.getPrice())
                .stock(item.getStock())
                .quantity(item.getQuantity())
                .build();
    }
}
