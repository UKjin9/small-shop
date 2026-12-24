package com.example.shop.cart.mapper;

import com.example.shop.cart.domain.CartItem;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CartMapper {
    List<CartItem> findAll(@Param("memberId") long memberId);

    int add(@Param("memberId") long memberId, @Param("productId") long productId,
            @Param("quantity") int quantity);

    int update(@Param("memberId") long memberId, @Param("cartId") long cartId,
               @Param("quantity") int quantity);

    int delete(@Param("memberId") long memberId, @Param("cartId") long cartId);
}
