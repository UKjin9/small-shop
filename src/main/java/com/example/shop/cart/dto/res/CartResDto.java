package com.example.shop.cart.dto.res;

import com.example.shop.cart.domain.CartItem;
import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class CartResDto {
    private final List<CartItemResDto> items;
    private final long total;

    public static CartResDto of(List<CartItem> items, long total) {
        List<CartItemResDto> cartItems = items.stream()
                .map(CartItemResDto::from)
                .toList();

        return new CartResDto(cartItems, total);
    }
}
