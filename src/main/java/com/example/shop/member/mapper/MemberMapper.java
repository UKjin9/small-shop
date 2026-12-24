package com.example.shop.member.mapper;

import lombok.Value;

import org.apache.ibatis.annotations.Mapper;
import java.util.Map;

// XML의 #{loginId} 등은 전달한 Map의 키를 읽는다.
@Mapper
public interface MemberMapper {
    @Value
    class Member {
        long memberId;
        String loginId;
        @lombok.ToString.Exclude
        String password;
        String role;
    }

    Member findByLoginId(Map<String, String> params);
    int insert(Map<String, String> params);
}
