package com.example.shop.member.service;

import com.example.shop.common.exception.BusinessException;
import com.example.shop.common.exception.ErrorCode;
import com.example.shop.member.domain.Member;
import com.example.shop.member.dto.req.LoginReqDto;
import com.example.shop.member.dto.req.SignupReqDto;
import com.example.shop.member.mapper.MemberMapper;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MemberService {
    private final MemberMapper mapper;
    private final PasswordEncoder encoder;

    public Member login(LoginReqDto form) {
        Member member = mapper.findByLoginId(form.getLoginId().strip());
        if (member == null || exceedsBcryptLimit(form.getPassword())
                || !encoder.matches(form.getPassword(), member.getPasswordHash())) {
            throw new BusinessException(ErrorCode.INVALID_LOGIN);
        }
        return member;
    }

    public void signup(SignupReqDto form) {
        if (exceedsBcryptLimit(form.getPassword())) {
            throw new BusinessException(ErrorCode.PASSWORD_TOO_LONG);
        }
        int inserted = mapper.insert(form.getLoginId().strip(), encoder.encode(form.getPassword()),
                form.getName().strip(), form.getEmail().toLowerCase(Locale.ROOT), form.getRole());
        if (inserted == 0) {
            throw new BusinessException(ErrorCode.DUPLICATE_MEMBER);
        }
    }

    private boolean exceedsBcryptLimit(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > 72;
    }
}
