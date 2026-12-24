package com.example.shop.product.service;

import com.example.shop.common.exception.BusinessException;
import com.example.shop.common.exception.ErrorCode;
import com.example.shop.product.domain.Product;
import com.example.shop.product.dto.req.ProductReqDto;
import com.example.shop.product.dto.res.ProductResDto;
import com.example.shop.product.dto.res.ProductSummaryResDto;
import com.example.shop.product.mapper.ProductMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductMapper mapper;

    public List<ProductSummaryResDto> findAll() {
        return mapper.findAll().stream().map(ProductSummaryResDto::from).toList();
    }

    public List<ProductResDto> findBySeller(long memberId) {
        return mapper.findBySeller(memberId).stream().map(ProductResDto::from).toList();
    }

    public ProductResDto findById(long id) {
        Product product = mapper.findById(id);
        if (product == null) {
            throw new BusinessException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        return ProductResDto.from(product);
    }

    public void register(long memberId, ProductReqDto form) {
        String description = form.getDescription() == null ? "" : form.getDescription();
        Product product = new Product(form.getProductName(), description, form.getPrice(), form.getStock());
        if (mapper.insert(memberId, product) == 0) {
            throw new BusinessException(ErrorCode.SELLER_NOT_FOUND);
        }
    }
}
