package com.example.shop.service.order;

import lombok.RequiredArgsConstructor;
import com.example.shop.mapper.order.OrderMapper;
import com.example.shop.mapper.notification.NotificationMapper;
import org.springframework.context.ApplicationEventPublisher;
import com.example.shop.mapper.order.OrderMapper.Line;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderMapper mapper;

    private final NotificationMapper notifications;
    private final ApplicationEventPublisher events;

    // 바로 구매의 재고 차감, 주문 저장, 장바구니 정리를 묶는다. 실행 중 예외가 전파되면 모두 되돌린다.
    @Transactional
    public long buyNow(Map<String, Object> params) {
        String loginId = (String) params.get("loginId");
        long productId = (Long) params.get("productId");
        int quantity = (Integer) params.get("quantity");
        if (quantity < 1) throw new IllegalArgumentException("수량은 1개 이상이어야 합니다.");
        var cart = mapper.lockCart(params);
        var line = new Line(productId, quantity);
        long orderId = purchase(loginId, List.of(line));
        // 장바구니에 구매량보다 많이 담겨 있었다면 차이만 남긴다.
        if (!cart.isEmpty()) {
            if (cart.get(0).getQuantity() > quantity) mapper.reduce(params);
            else mapper.remove(params);
        }
        return orderId;
    }

    // 장바구니 행을 잠그고 저장된 수량으로 전체 주문을 처리한다. 한 상품이라도 실패하면 전체가 취소된다.
    @Transactional
    public long buyCart(String loginId) {
        var cart = mapper.lockCart(Map.of("loginId", loginId));
        if (cart.isEmpty()) throw new IllegalArgumentException("구매할 상품이 없습니다.");
        long orderId = purchase(loginId, cart);
        for (Line line : cart) mapper.remove(Map.of("loginId", loginId, "productId", line.getProductId()));
        return orderId;
    }

    // 두 구매 방식이 공유하는 처리다. 호출한 메서드의 트랜잭션 안에서 실행된다.
    private long purchase(String loginId, List<Line> lines) {
        var prices = new ArrayList<Integer>();
        long total = 0;
        for (Line line : lines) {
            // 재고가 충분한 경우에만 차감하고 그 시점의 DB 가격을 받는다. 변경된 행이 없으면 null이다.
            Integer price = mapper.deductStock(Map.of(
                    "productId", line.getProductId(), "quantity", line.getQuantity()));
            if (price == null) throw new IllegalArgumentException("상품이 없거나 재고가 부족합니다. 구매가 취소되었습니다.");
            prices.add(price);
            // 곱셈 전에 long으로 변환하고 orders.total_price의 INTEGER 범위를 확인한다.
            total += (long) price * line.getQuantity();
            if (total > Integer.MAX_VALUE) throw new IllegalArgumentException("주문 금액이 너무 큽니다. 수량을 줄여 주세요.");
        }
        // 주문 한 건의 번호를 받아 각 상품의 구매 수량과 당시 단가를 연결한다.
        long orderId = mapper.insertOrder(Map.of("loginId", loginId, "total", (int) total));
        for (int i = 0; i < lines.size(); i++) {
            Line line = lines.get(i);
            mapper.insertItem(Map.of("orderId", orderId, "productId", line.getProductId(),
                    "quantity", line.getQuantity(), "price", prices.get(i)));
        }
        // 주문 상품별 알림을 저장하고 메일 발송 이벤트를 보낸다. 메일 처리는 커밋 후 시작한다.
        for (var sale : notifications.createForOrder(orderId)) {
            events.publishEvent(sale);
        }
        return orderId;
    }
}
