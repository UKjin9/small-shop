package com.example.shop.notification.controller;

import com.example.shop.common.auth.LoginSession;
import com.example.shop.notification.dto.res.NotificationResDto;
import com.example.shop.notification.service.NotificationService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService service;

    // 판매자 화면의 JavaScript가 요청하면 로그인한 판매자의 최근 알림을 JSON으로 응답한다.
    @GetMapping("/api/seller/notifications")
    public List<NotificationResDto> recent(@SessionAttribute(LoginSession.MEMBER_ID) long memberId) {
        return service.recent(memberId);
    }
}
