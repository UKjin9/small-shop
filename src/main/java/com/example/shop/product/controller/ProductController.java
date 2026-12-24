package com.example.shop.product.controller;

import com.example.shop.common.auth.LoginSession;
import com.example.shop.product.dto.req.ProductReqDto;
import com.example.shop.product.dto.res.ProductResDto;
import com.example.shop.product.service.ProductService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/seller/products")
@RequiredArgsConstructor
public class ProductController {
    private final ProductService service;

    @GetMapping
    public List<ProductResDto> myProducts(@SessionAttribute(LoginSession.MEMBER_ID) long memberId) {
        return service.findBySeller(memberId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@Valid @RequestBody ProductReqDto product,
                         @SessionAttribute(LoginSession.MEMBER_ID) long memberId) {
        service.register(memberId, product);
    }
}
