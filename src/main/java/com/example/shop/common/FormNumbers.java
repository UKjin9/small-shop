package com.example.shop.common;

import java.util.Map;

// Map으로 받은 상품 번호와 수량은 문자열이다. 잘못된 숫자는 DB 호출 전에 400으로 응답한다.
public final class FormNumbers {
    static class InvalidNumber extends RuntimeException {}

    private FormNumbers() {}

    public static long id(Map<String, String> form, String key) {
        try {
            return Long.parseLong(form.get(key));
        } catch (NumberFormatException e) {
            throw new InvalidNumber();
        }
    }

    public static int quantity(Map<String, String> form) {
        try {
            return Integer.parseInt(form.get("quantity"));
        } catch (NumberFormatException e) {
            throw new InvalidNumber();
        }
    }
}
