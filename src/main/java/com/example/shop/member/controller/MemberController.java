package com.example.shop.member.controller;

import com.example.shop.common.auth.LoginSession;
import com.example.shop.member.dto.req.LoginReqDto;
import com.example.shop.member.dto.req.SignupReqDto;
import com.example.shop.member.dto.res.SessionResDto;
import com.example.shop.member.service.MemberService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MemberController {
    private final MemberService service;
    private final LoginSession loginSession;

    @GetMapping("/session")
    public ResponseEntity<SessionResDto> session(Authentication user) {
        if (user == null) return ResponseEntity.noContent().build();
        String role = user.getAuthorities().iterator().next().getAuthority();
        return ResponseEntity.ok(new SessionResDto(user.getName(), role));
    }

    @PostMapping("/login")
    public SessionResDto login(@Valid @RequestBody LoginReqDto form, HttpServletRequest request,
                               HttpServletResponse response) {
        var member = service.login(form);
        loginSession.login(request, response, member.getMemberId(), member.getLoginId(), member.getRole());
        return new SessionResDto(member.getLoginId(), member.getRole());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpSession session) {
        SecurityContextHolder.clearContext();
        session.invalidate();
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@Valid @RequestBody SignupReqDto form) {
        service.signup(form);
    }
}
