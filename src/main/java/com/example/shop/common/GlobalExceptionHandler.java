package com.example.shop.common;

import com.example.shop.cart.controller.CartController;
import com.example.shop.order.controller.OrderController;
import com.example.shop.product.controller.BuyerController;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MissingServletRequestParameterException;

// 화면 요청의 숫자 변환 오류만 처리한다. 주문 실패는 원래 화면의 안내 문구를 유지한다.
@ControllerAdvice(assignableTypes = {CartController.class, OrderController.class, BuyerController.class})
public class GlobalExceptionHandler {
    @ExceptionHandler({FormNumbers.InvalidNumber.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String invalidNumber(Model model) {
        model.addAttribute("message", "상품 번호, 장바구니 번호 또는 수량을 숫자로 입력해 주세요.");
        return "invalidInput";
    }
}
