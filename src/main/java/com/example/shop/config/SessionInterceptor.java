package com.example.shop.config;

import com.example.shop.common.SessionUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

public class SessionInterceptor implements HandlerInterceptor {
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws IOException {
        // CSS, JavaScript 등 정적 파일 요청은 그대로 통과시킨다.
        if (!(handler instanceof HandlerMethod)) return true;

        // 기존 세션만 조회한다. 로그인하지 않았다면 컨트롤러 실행을 중단한다.
        var session = request.getSession(false);
        if (session == null || SessionUtil.getLoginId(session) == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }

        // 실제 매핑된 경로를 기준으로 로그인 시 DB에서 읽어 둔 권한을 확인한다.
        String path = (String) request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        Object role = SessionUtil.getRole(session);
        if ("/".equals(path) || "/logout".equals(path)) return true;

        // /cart/update의 첫 구간은 cart다. 새 경로는 허용하기 전까지 차단한다.
        boolean allowed = switch (path.split("/", 3)[1]) {
            case "seller" -> "SELLER".equals(role);
            case "products", "cart", "orders" -> "BUYER".equals(role);
            default -> false;
        };
        if (!allowed) response.sendError(HttpServletResponse.SC_FORBIDDEN);
        return allowed;
    }
}
