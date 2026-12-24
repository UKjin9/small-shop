package com.example.shop.order.domain;

import lombok.Getter;

// 재고를 차감한 시점의 단가와 구매 수량을 함께 보관한다.
@Getter
public class OrderItem {
    private final long productId;
    private final int quantity;
    private final int price;

    private OrderItem(long productId, int quantity, int price) {
        if (productId <= 0 || quantity <= 0 || price <= 0) {
            throw new IllegalArgumentException("상품 번호, 수량, 단가는 모두 양수여야 합니다.");
        }
        this.productId = productId;
        this.quantity = quantity;
        this.price = price;
    }

    public static OrderItem of(OrderLine line, int unitPrice) {
        return new OrderItem(line.getProductId(), line.getQuantity(), unitPrice);
    }

    public long calculateSubtotal() {
        return (long) price * quantity;
    }
}
