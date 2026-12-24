package com.example.shop.notification.service;

import com.example.shop.notification.mapper.NotificationMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationMapper mapper;

    // 로그인한 판매자의 최근 알림만 조회한다.
    public List<NotificationMapper.Notice> recent(String loginId) {
        return mapper.recent(loginId);
    }
}
