package com.example.shop.member;

import com.example.shop.member.domain.Member;
import com.example.shop.member.dto.req.LoginReqDto;
import com.example.shop.member.dto.req.SignupReqDto;
import com.example.shop.member.mapper.MemberMapper;
import com.example.shop.member.service.MemberService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class MemberServiceTest {
    private final MemberMapper mapper = mock(MemberMapper.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final MemberService service = new MemberService(mapper, encoder);

    @Test
    void signupPersistsOnlyEncodedPassword() {
        when(encoder.encode("input")).thenReturn("encoded");
        when(mapper.insert("buyer", "encoded", "B", "b@example.org", "BUYER")).thenReturn(1);
        service.signup(new SignupReqDto("buyer", "input", "B", "B@example.org", "BUYER"));
        verify(mapper).insert("buyer", "encoded", "B", "b@example.org", "BUYER");
    }

    @Test
    void loginUsesTheInjectedEncoder() {
        when(mapper.findByLoginId("buyer")).thenReturn(new Member(17, "buyer", "encoded", "BUYER"));
        when(encoder.matches("input", "encoded")).thenReturn(true);
        assertEquals(17, service.login(new LoginReqDto("buyer", "input")).getMemberId());
        verify(encoder).matches("input", "encoded");
    }
}
