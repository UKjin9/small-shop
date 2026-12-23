package com.example.shop.mapper.cart;

import lombok.Value;

import java.util.Map;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

// 메서드 이름은 CartMapper.xml의 id와 연결된다. @Param은 SQL에서 사용할 인자 이름을 지정한다.
@Mapper
public interface CartMapper {
    @Value
    class Item {
        long cartId;
        long productId;
        String productName;
        int price;
        int stock;
        int quantity;

        public long subtotal() {
            return (long) price * quantity;
        }
    }

    List<Item> findAll(@Param("loginId") String loginId);
    int add(Map<String, Object> params);
    int update(Map<String, Object> params);
    int delete(Map<String, Object> params);
}
