package com.example.shop.notification.service;

import com.example.shop.notification.dto.res.NotificationResDto;
import com.example.shop.notification.mapper.NotificationMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationMapper mapper;
    private final ApplicationEventPublisher events;

    public List<NotificationResDto> recent(long memberId) {
        return mapper.recent(memberId).stream().map(NotificationResDto::from).toList();
    }

    // 주문 트랜잭션에서 알림을 저장한다. 메일 리스너는 커밋된 경우에만 실행된다.
    public void notifySale(long orderId) {
        mapper.createForOrder(orderId).forEach(events::publishEvent);
    }
}
