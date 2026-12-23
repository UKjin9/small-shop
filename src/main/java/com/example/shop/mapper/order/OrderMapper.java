package com.example.shop.mapper.order;

import lombok.Value;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import java.util.Map;

// SQL에서 Map의 키로 값을 읽는다. Line은 장바구니 조회 결과에 사용한다.
@Mapper
public interface OrderMapper {
    @Value
    class Line {
        long productId;
        int quantity;
    }

    List<Line> lockCart(Map<String, Object> params);
    void remove(Map<String, Object> params);
    void reduce(Map<String, Object> params);
    Integer deductStock(Map<String, Object> params);
    long insertOrder(Map<String, Object> params);
    void insertItem(Map<String, Object> params);
}
