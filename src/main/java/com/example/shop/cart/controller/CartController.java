package com.example.shop.cart.controller;

import com.example.shop.common.FormNumbers;
import com.example.shop.common.SessionUtil;
import lombok.RequiredArgsConstructor;
import com.example.shop.cart.service.CartService;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {
    private final CartService service;

    // 로그인한 구매자의 장바구니를 조회하고 상품별 소계를 더해 합계를 계산한다.
    @GetMapping
    public String cart(HttpSession session, Model model) {
        String loginId = SessionUtil.getLoginId(session);
        var items = service.findAll(loginId);
        model.addAttribute("loginId", loginId);
        model.addAttribute("shopName", "작은상점");
        model.addAttribute("items", items);
        model.addAttribute("total", service.total(items));
        return "cart";
    }

    // 같은 상품을 다시 담으면 수량을 더한다. 재고를 넘으면 다음 화면에 오류를 표시한다.
    @PostMapping("/add")
    public String add(@RequestParam Map<String, String> form,
                      HttpSession session, RedirectAttributes redirect) {
        String loginId = SessionUtil.getLoginId(session);
        if (!service.add(loginId, FormNumbers.id(form, "productId"), FormNumbers.quantity(form))) {
            redirect.addFlashAttribute("error", "담을 수 없습니다. 기존 수량과 상품 재고를 확인해 주세요.");
        }
        return "redirect:/cart";
    }

    // cartId는 장바구니 행 번호다. 요청한 수량으로 해당 행을 변경한다.
    @PostMapping("/update")
    public String update(@RequestParam Map<String, String> form,
                         HttpSession session, RedirectAttributes redirect) {
        String loginId = SessionUtil.getLoginId(session);
        if (!service.update(loginId, FormNumbers.id(form, "cartId"), FormNumbers.quantity(form))) {
            redirect.addFlashAttribute("error", "변경할 수 없습니다. 상품과 재고 수량을 확인해 주세요.");
        }
        return "redirect:/cart";
    }

    // 구매자 본인의 장바구니에서 해당 행만 삭제한다. 상품과 재고는 그대로 유지된다.
    @PostMapping("/delete")
    public String delete(@RequestParam Map<String, String> form, HttpSession session) {
        String loginId = SessionUtil.getLoginId(session);
        service.delete(loginId, FormNumbers.id(form, "cartId"));
        return "redirect:/cart";
    }
}
