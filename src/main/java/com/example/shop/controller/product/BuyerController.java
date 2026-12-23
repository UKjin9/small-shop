package com.example.shop.controller.product;

import com.example.shop.common.SessionUtil;
import lombok.RequiredArgsConstructor;
import com.example.shop.service.product.ProductService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/products")
@RequiredArgsConstructor
public class BuyerController {
    private final ProductService service;

    // 모든 판매자의 상품 요약을 조회해 목록 화면에 전달한다.
    @GetMapping
    public String products(HttpSession session, Model model) {
        String loginId = SessionUtil.getLoginId(session);
        model.addAttribute("loginId", loginId);
        model.addAttribute("shopName", "작은상점");
        model.addAttribute("seller", false);
        model.addAttribute("products", service.findAll());
        return "index";
    }

    // /products/detail?id=10에서 쿼리 파라미터 id로 상품 한 건을 조회한다.
    @GetMapping("/detail")
    public String detail(@RequestParam long id, HttpSession session, Model model) {
        String loginId = SessionUtil.getLoginId(session);
        model.addAttribute("loginId", loginId);
        model.addAttribute("shopName", "작은상점");
        var product = service.findById(id);
        if (product == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("product", product);
        model.addAttribute("productId", id);
        return "detail";
    }
}
