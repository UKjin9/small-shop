package com.example.shop.cart.service;

import com.example.shop.cart.mapper.CartMapper;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CartService {
    private final CartMapper mapper;

    public List<CartMapper.Item> findAll(String loginId) {
        return mapper.findAll(loginId);
    }

    public long total(List<CartMapper.Item> items) {
        return items.stream().mapToLong(CartMapper.Item::subtotal).sum();
    }

    // SQL에서 재고와 기존 수량을 함께 확인한다. 변경한 행이 없으면 false다.
    public boolean add(String loginId, long productId, int quantity) {
        return quantity > 0 && mapper.add(Map.of("loginId", loginId,
                "productId", productId, "quantity", quantity)) == 1;
    }

    public boolean update(String loginId, long cartId, int quantity) {
        return quantity > 0 && mapper.update(Map.of("loginId", loginId,
                "cartId", cartId, "quantity", quantity)) == 1;
    }

    public void delete(String loginId, long cartId) {
        mapper.delete(Map.of("loginId", loginId, "cartId", cartId));
    }
}
