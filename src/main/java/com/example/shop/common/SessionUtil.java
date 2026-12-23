package com.example.shop.common;

import jakarta.servlet.http.HttpSession;

// 세션 키와 타입 변환을 한 곳에서 관리한다. 접근 권한은 SessionInterceptor가 검사한다.
public final class SessionUtil {
    private SessionUtil() {}

    public static void login(HttpSession session, long memberId, String loginId, String role) {
        session.setAttribute("memberId", memberId);
        session.setAttribute("loginId", loginId);
        session.setAttribute("role", role);
    }

    public static String getLoginId(HttpSession session) {
        return session == null ? null : (String) session.getAttribute("loginId");
    }

    public static String getRole(HttpSession session) {
        return (String) session.getAttribute("role");
    }
}
