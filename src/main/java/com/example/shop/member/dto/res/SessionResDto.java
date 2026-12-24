package com.example.shop.member.dto.res;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class SessionResDto {
    private final String loginId;
    private final String role;
}
