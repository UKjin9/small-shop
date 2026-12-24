package com.example.shop.order.mapper;

import com.example.shop.order.domain.OrderItem;
import com.example.shop.order.domain.OrderLine;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface OrderMapper {
    List<OrderLine> lockCart(@Param("memberId") long memberId, @Param("productId") Long productId);

    void remove(@Param("memberId") long memberId, @Param("productId") long productId);

    void removePurchased(@Param("orderId") long orderId);

    void reduce(@Param("memberId") long memberId, @Param("productId") long productId,
                @Param("quantity") int quantity);

    Integer deductStock(OrderLine line);

    Long insertOrder(@Param("memberId") long memberId, @Param("total") int total);

    void insertItems(@Param("orderId") long orderId, @Param("items") List<OrderItem> items);
}
