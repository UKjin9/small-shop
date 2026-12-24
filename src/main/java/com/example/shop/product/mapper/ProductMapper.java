package com.example.shop.product.mapper;

import lombok.Value;

import java.util.Map;

import com.example.shop.product.domain.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

// 메서드 이름은 ProductMapper.xml의 id와 연결된다. @Param은 SQL에서 사용할 인자 이름을 지정한다.
@Mapper
public interface ProductMapper {
    @Value
    class Summary {
        long productId;
        String productName;
        int price;
        int stock;
    }

    List<Summary> findAll();
    Product findById(@Param("productId") long productId);

    int insert(Map<String, Object> params);
    List<Product> findBySeller(@Param("loginId") String loginId);
}
