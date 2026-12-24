package com.example.shop.cart.controller;

import com.example.shop.cart.dto.req.CartQuantityReqDto;
import com.example.shop.cart.dto.res.CartResDto;
import com.example.shop.cart.service.CartService;
import com.example.shop.common.auth.LoginSession;
import com.example.shop.product.dto.req.ProductQuantityReqDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {
    private final CartService cartService;

    @GetMapping
    public CartResDto getCart(@SessionAttribute(LoginSession.MEMBER_ID) long memberId) {
        return cartService.getCart(memberId);
    }

    @PostMapping("/items")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void add(@Valid @RequestBody ProductQuantityReqDto item,
                    @SessionAttribute(LoginSession.MEMBER_ID) long memberId) {
        cartService.add(memberId, item.getProductId(), item.getQuantity());
    }

    // 수량 자체를 새 값으로 교체한다. 같은 요청을 반복해도 수량을 더하지 않는다.
    @PutMapping("/items/{cartId}/quantity")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable long cartId, @Valid @RequestBody CartQuantityReqDto change,
                       @SessionAttribute(LoginSession.MEMBER_ID) long memberId) {
        cartService.update(memberId, cartId, change.getQuantity());
    }

    @DeleteMapping("/items/{cartId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long cartId, @SessionAttribute(LoginSession.MEMBER_ID) long memberId) {
        cartService.delete(memberId, cartId);
    }
}
