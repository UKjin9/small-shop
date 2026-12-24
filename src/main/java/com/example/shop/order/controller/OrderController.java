package com.example.shop.order.controller;

import com.example.shop.common.auth.LoginSession;
import com.example.shop.order.dto.res.OrderResDto;
import com.example.shop.order.service.OrderService;
import com.example.shop.product.dto.req.ProductQuantityReqDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService service;

    @PostMapping("/direct")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResDto direct(@Valid @RequestBody ProductQuantityReqDto item,
                              @SessionAttribute(LoginSession.MEMBER_ID) long memberId) {
        return new OrderResDto(service.buyNow(memberId, item.getProductId(), item.getQuantity()));
    }

    @PostMapping("/cart")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResDto cart(@SessionAttribute(LoginSession.MEMBER_ID) long memberId) {
        return new OrderResDto(service.buyCart(memberId));
    }
}
