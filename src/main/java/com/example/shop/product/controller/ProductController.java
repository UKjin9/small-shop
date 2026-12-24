package com.example.shop.product.controller;

import com.example.shop.common.SessionUtil;
import lombok.RequiredArgsConstructor;
import com.example.shop.product.service.ProductService;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/seller")
@RequiredArgsConstructor
public class ProductController {
    private final ProductService service;

    // 세션의 loginId로 본인이 등록한 상품만 조회한다.
    @GetMapping
    public String myProducts(HttpSession session, Model model) {
        String loginId = SessionUtil.getLoginId(session);
        model.addAttribute("loginId", loginId);
        model.addAttribute("shopName", "작은상점");
        model.addAttribute("seller", true);
        model.addAttribute("products", service.findBySeller(loginId));
        return "index";
    }

    // 판매자가 상품 정보를 입력할 화면을 연다.
    @GetMapping("/products/new")
    public String form() {
        return "productForm";
    }

    // 상품 입력값을 검사한 뒤 세션의 아이디로 판매자를 지정해 등록한다.
    @PostMapping("/products")
    public String register(@RequestParam Map<String, String> form,
                           HttpSession session, Model model) {
        String loginId = SessionUtil.getLoginId(session);
        String error = service.register(loginId, form);
        if (error != null) {
            model.addAttribute("product", form);
            model.addAttribute("error", error);
            return "productForm";
        }
        return "redirect:/seller";
    }
}
