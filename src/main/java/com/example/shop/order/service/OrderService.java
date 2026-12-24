package com.example.shop.order.service;

import com.example.shop.common.exception.BusinessException;
import com.example.shop.common.exception.ErrorCode;
import com.example.shop.notification.service.NotificationService;
import com.example.shop.order.domain.OrderItem;
import com.example.shop.order.domain.OrderLine;
import com.example.shop.order.mapper.OrderMapper;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderService {
    // 한 번에 바인딩하는 SQL 파라미터 수를 제한한다.
    private static final int INSERT_BATCH_SIZE = 1000;

    private final OrderMapper mapper;
    private final NotificationService notifications;

    @Transactional
    public long buyNow(long memberId, long productId, int quantity) {
        if (quantity < 1) {
            throw new BusinessException(ErrorCode.INVALID_QUANTITY);
        }

        List<OrderLine> cart = mapper.lockCart(memberId, productId);
        long orderId = purchase(memberId, List.of(new OrderLine(productId, quantity)));
        if (!cart.isEmpty()) {
            if (cart.getFirst().getQuantity() > quantity) {
                mapper.reduce(memberId, productId, quantity);
            } else {
                mapper.remove(memberId, productId);
            }
        }
        return orderId;
    }

    @Transactional
    public long buyCart(long memberId) {
        // 상품 번호를 생략하면 구매자의 전체 장바구니를 상품 번호 순으로 잠근다.
        List<OrderLine> cart = mapper.lockCart(memberId, null);
        if (cart.isEmpty()) {
            throw new BusinessException(ErrorCode.EMPTY_CART);
        }

        long orderId = purchase(memberId, cart);
        // 잠금 이후 새로 담긴 상품은 지우지 않는다.
        mapper.removePurchased(orderId);
        return orderId;
    }

    private long purchase(long memberId, List<OrderLine> lines) {
        List<OrderItem> items = new ArrayList<>(lines.size());
        long total = 0;
        for (OrderLine line : lines) {
            OrderItem item = deductStock(line);
            total += item.calculateSubtotal();
            if (total > Integer.MAX_VALUE) {
                throw new BusinessException(ErrorCode.ORDER_AMOUNT_EXCEEDED);
            }
            items.add(item);
        }

        Long orderId = mapper.insertOrder(memberId, (int) total);
        if (orderId == null) {
            throw new BusinessException(ErrorCode.BUYER_ACCESS_DENIED);
        }
        saveItems(orderId, items);
        notifications.notifySale(orderId);
        return orderId;
    }

    private void saveItems(long orderId, List<OrderItem> items) {
        for (int start = 0; start < items.size(); start += INSERT_BATCH_SIZE) {
            int end = Math.min(start + INSERT_BATCH_SIZE, items.size());
            mapper.insertItems(orderId, items.subList(start, end));
        }
    }

    private OrderItem deductStock(OrderLine line) {
        // UPDATE ... RETURNING은 재고가 충분할 때만 차감하고 그 순간의 단가를 돌려준다.
        Integer price = mapper.deductStock(line);
        if (price == null) {
            throw new BusinessException(ErrorCode.PRODUCT_UNAVAILABLE);
        }
        return OrderItem.of(line, price);
    }
}
