package com.example.shop.member.service;

import lombok.RequiredArgsConstructor;
import java.util.Map;
import com.example.shop.member.mapper.MemberMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MemberService {
    private final MemberMapper mapper;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    // DB에 저장된 해시와 입력 비밀번호를 matches로 비교한다. 실패하면 null을 반환한다.
    public MemberMapper.Member login(Map<String, String> form) {
        String password = form.getOrDefault("password", "");
        // 비밀번호는 Java에서 비교하므로 조회 SQL에는 아이디만 전달한다.
        var member = mapper.findByLoginId(Map.of("loginId", form.getOrDefault("loginId", "").strip()));
        if (member == null || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72
                || !encoder.matches(password, member.getPassword())) {
            return null;
        }
        return member;
    }

    // 비밀번호는 BCrypt 해시로 저장한다. 중복으로 INSERT가 생략되면 변경된 행 수가 0이다.
    public boolean signup(Map<String, String> form) {
        var params = Map.of(
                "loginId", form.get("loginId").strip(),
                "password", encoder.encode(form.get("password")),
                "name", form.get("name").strip(),
                "email", form.get("email").toLowerCase(java.util.Locale.ROOT),
                "role", form.get("role"));
        return mapper.insert(params) == 1;
    }
}
