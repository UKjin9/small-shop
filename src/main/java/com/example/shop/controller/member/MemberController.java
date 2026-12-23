package com.example.shop.controller.member;

import com.example.shop.common.SessionUtil;
import lombok.RequiredArgsConstructor;
import com.example.shop.service.member.MemberService;
import java.nio.charset.StandardCharsets;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequiredArgsConstructor
public class MemberController {
    private final MemberService service;
    final String EMAIL_REGEX = "[a-zA-Z0-9.!#$%&'*+/=?^_`{|}~-]+";

    // 이미 로그인했다면 홈으로 보내 회원 유형에 맞는 화면을 열어 준다.
//    삼항연산자를ㅆ지않는다
    @GetMapping("/login")
    public String login(HttpSession session) {


        return SessionUtil.getLoginId(session) == null ? "login" : "redirect:/";
    }

    // 로그인 폼에서 아이디와 비밀번호를 받아 회원 조회와 검증을 서비스에 맡긴다.
    @PostMapping("/login")
    public String login(@RequestParam Map<String, String> form,
                        HttpServletRequest request) {
        var member = service.login(form);
        if (member == null) return "redirect:/login?error";

        // 로그인 전 세션을 폐기하고 새 세션을 발급해 기존 세션 ID가 재사용되지 않도록 한다.
        request.getSession().invalidate();
        HttpSession session = request.getSession(true);
        // 회원 번호는 DB 기본키, loginId는 로그인 아이디, role은 접근 권한이다. 비밀번호는 세션에 담지 않는다.
        SessionUtil.login(session, member.getMemberId(), member.getLoginId(), member.getRole());
        return "redirect:/";
    }

    // 로그아웃할 때 세션을 무효화해 로그인 정보를 지운다.
    @PostMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }

    // 회원 유형을 선택할 수 있는 가입 화면을 연다.
    @GetMapping("/signup")
    public String signup() {
        return "signup";
    }

    // 누락된 입력값은 빈 문자열로 받아 공백과 함께 검사한다.
    @PostMapping("/signup")
    public String register(@RequestParam Map<String, String> form, Model model , RegisterationInfo info) {
        String loginId = form.getOrDefault("loginId", "");
        String password = form.getOrDefault("password", "");
        String name = form.getOrDefault("name", "");
        String email = form.getOrDefault("email", "");
        String role = form.getOrDefault("role", "");

        if (!role.equals("BUYER") && !role.equals("SELLER")) {
            model.addAttribute("error", "구매자 또는 판매자를 선택해 주세요.");
        } else if (loginId.isBlank() || loginId.length() > 50) {
            model.addAttribute("error", "아이디를 1~50자로 입력해 주세요.");
        } else if (password.isBlank()) {
            model.addAttribute("error", "비밀번호를 입력해 주세요.");
        } else if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            model.addAttribute("error", "비밀번호는 72바이트 이내로 입력해 주세요.");
        } else if (name.isBlank() || name.length() > 50) {
            model.addAttribute("error", "이름을 1~50자로 입력해 주세요.");
        } else if (email.isBlank() || email.length() > 100 || !isValidEmail(email)) {
            model.addAttribute("error", "올바른 이메일 주소를 100자 이내로 입력해 주세요.");
        } else if (!service.signup(form)) {
            model.addAttribute("error", "이미 사용 중인 아이디 또는 이메일입니다.");
        } else {
            return "redirect:/login?joined=true";
        }
        // 오류가 나면 비밀번호를 제외한 입력값만 다시 표시한다.
        model.addAttribute("values", Map.of("loginId", loginId, "name", name, "email", email, "role", role));
        return "signup";
    }

    // @ 앞의 점 위치와 도메인 각 구간의 문자 및 하이픈 위치를 확인한다.
    private boolean isValidEmail(String email) {

        int at = email.indexOf('@');
        if (at < 1 || at > 64 || at != email.lastIndexOf('@')) return false;
        String local = email.substring(0, at);
        if (local.startsWith(".") || local.endsWith(".") || local.contains("..")) return false;
        if (!local.matches(EMAIL_REGEX)) return false;

        String domain = email.substring(at + 1);
        for (String part : domain.split("\\.", -1)) {
            if (!part.matches("[a-zA-Z0-9-]{1,63}") || part.startsWith("-") || part.endsWith("-")) {
                return false;
            }
        }
        return true;
    }
}
