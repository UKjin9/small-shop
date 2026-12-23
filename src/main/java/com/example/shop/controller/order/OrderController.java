package com.example.shop.controller.order;

import com.example.shop.common.FormNumbers;
import com.example.shop.common.SessionUtil;
import lombok.RequiredArgsConstructor;
import com.example.shop.service.order.OrderService;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService service;

    // 상세 화면에서 선택한 수량만 구매한다. 리다이렉트 후 한 번 표시할 결과를 FlashAttribute에 담는다.
    @PostMapping("/direct")
    public String direct(@RequestParam Map<String, String> form,
                         HttpSession session, RedirectAttributes redirect) {
        String loginId = SessionUtil.getLoginId(session);
        long productId = FormNumbers.id(form, "productId");
        Map<String, Object> params = Map.of("loginId", loginId, "productId", productId,
                "quantity", FormNumbers.quantity(form));
        try {
            long id = service.buyNow(params);
            redirect.addFlashAttribute("orderId", id);
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        redirect.addAttribute("id", productId);
        return "redirect:/products/detail";
    }

    // 현재 구매자의 장바구니 전체를 주문하고 결과를 장바구니 화면에 표시한다.
    @PostMapping("/cart")
    public String cart(HttpSession session, RedirectAttributes redirect) {
        String loginId = SessionUtil.getLoginId(session);
        try {
            long id = service.buyCart(loginId);
            redirect.addFlashAttribute("orderId", id);
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cart";
    }
}
