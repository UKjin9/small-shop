package com.example.shop.cart.service;

import com.example.shop.cart.domain.CartItem;
import com.example.shop.cart.dto.res.CartResDto;
import com.example.shop.cart.mapper.CartMapper;
import com.example.shop.common.exception.BusinessException;
import com.example.shop.common.exception.ErrorCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CartService {
    private final CartMapper cartMapper;

    public CartResDto getCart(long memberId) {
        List<CartItem> items = cartMapper.findAll(memberId);
        long total = items.stream().mapToLong(CartItem::calculateSubtotal).sum();
        return CartResDto.of(items, total);
    }

    public void add(long memberId, long productId, int quantity) {
        if (cartMapper.add(memberId, productId, quantity) == 0) {
            throw new BusinessException(ErrorCode.CART_ADD_FAILED);
        }
    }

    public void update(long memberId, long cartId, int quantity) {
        if (cartMapper.update(memberId, cartId, quantity) == 0) {
            throw new BusinessException(ErrorCode.CART_UPDATE_FAILED);
        }
    }

    public void delete(long memberId, long cartId) {
        cartMapper.delete(memberId, cartId);
    }
}
