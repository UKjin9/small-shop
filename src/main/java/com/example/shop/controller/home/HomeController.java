package com.example.shop.controller.home;

import com.example.shop.common.SessionUtil;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {
    // 로그인한 회원의 권한에 따라 판매자 화면 또는 구매자 화면으로 이동한다.
    @GetMapping("/")
    public String home(HttpSession session) {
        Object role = SessionUtil.getRole(session);
        if ("SELLER".equals(role)) return "redirect:/seller";
        if ("BUYER".equals(role)) return "redirect:/products";
        return "redirect:/login";
    }

}
