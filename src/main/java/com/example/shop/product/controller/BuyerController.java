package com.example.shop.product.controller;

import com.example.shop.product.dto.res.ProductResDto;
import com.example.shop.product.dto.res.ProductSummaryResDto;
import com.example.shop.product.service.ProductService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class BuyerController {
    private final ProductService service;

    @GetMapping
    public List<ProductSummaryResDto> products() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public ProductResDto detail(@PathVariable long id) {
        return service.findById(id);
    }
}
