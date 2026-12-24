package com.example.shop.common.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    INVALID_LOGIN(HttpStatus.UNAUTHORIZED, "아이디와 비밀번호를 확인해 주세요."),
    DUPLICATE_MEMBER(HttpStatus.CONFLICT, "이미 사용 중인 아이디 또는 이메일입니다."),
    PASSWORD_TOO_LONG(HttpStatus.BAD_REQUEST, "비밀번호는 72바이트 이내로 입력해 주세요."),
    SELLER_NOT_FOUND(HttpStatus.BAD_REQUEST, "판매자 정보를 확인할 수 없습니다. 다시 로그인해 주세요."),
    PRODUCT_NOT_FOUND(HttpStatus.NOT_FOUND, "상품을 찾을 수 없습니다."),
    INVALID_QUANTITY(HttpStatus.BAD_REQUEST, "수량은 1개 이상이어야 합니다."),
    BUYER_ACCESS_DENIED(HttpStatus.FORBIDDEN, "구매 권한을 확인해 주세요."),
    CART_ADD_FAILED(HttpStatus.CONFLICT, "담을 수 없습니다. 기존 수량과 상품 재고를 확인해 주세요."),
    CART_UPDATE_FAILED(HttpStatus.CONFLICT, "변경할 수 없습니다. 상품과 재고 수량을 확인해 주세요."),
    EMPTY_CART(HttpStatus.CONFLICT, "구매할 상품이 없습니다."),
    PRODUCT_UNAVAILABLE(HttpStatus.CONFLICT, "상품이 없거나 재고가 부족합니다. 구매가 취소되었습니다."),
    ORDER_AMOUNT_EXCEEDED(HttpStatus.CONFLICT, "주문 금액이 너무 큽니다. 수량을 줄여 주세요.");

    private final HttpStatus status;
    private final String message;
}
