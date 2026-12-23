package com.example.shop.controller.notification;

import com.example.shop.common.SessionUtil;
import lombok.RequiredArgsConstructor;
import com.example.shop.service.notification.NotificationService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService service;

    // 판매자 화면의 JavaScript가 요청하면 로그인한 판매자의 최근 알림을 JSON으로 응답한다.
    @GetMapping("/seller/notifications")
    public ResponseEntity<?> recent(HttpSession session) {
        String loginId = SessionUtil.getLoginId(session);
        return ResponseEntity.ok(service.recent(loginId));
    }
}
