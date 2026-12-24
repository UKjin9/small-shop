package com.example.shop.product.mapper;

import com.example.shop.product.domain.Product;
import com.example.shop.product.domain.ProductSummary;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ProductMapper {
    List<ProductSummary> findAll();

    Product findById(@Param("productId") long productId);

    int insert(@Param("memberId") long memberId, @Param("product") Product product);

    List<Product> findBySeller(@Param("memberId") long memberId);
}
