package com.example.shop.common.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LoginSession {
    public static final String MEMBER_ID = "memberId";

    private final SecurityContextRepository repository;

    public void login(HttpServletRequest request, HttpServletResponse response,
                      long memberId, String loginId, String role) {
        var previous = request.getSession(false);
        if (previous != null) previous.invalidate();
        request.getSession(true).setAttribute(MEMBER_ID, memberId);

        // 세션에는 인증된 아이디와 권한만 포함하고 비밀번호 해시는 보관하지 않는다.
        var authority = new SimpleGrantedAuthority(role);
        var authentication = UsernamePasswordAuthenticationToken.authenticated(loginId, null, List.of(authority));
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        repository.saveContext(context, request, response);
    }
}
