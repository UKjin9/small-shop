package com.example.shop.member.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class Member {
    private final long memberId;
    private final String loginId;
    private final String passwordHash;
    private final String role;
}
