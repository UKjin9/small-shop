package com.example.shop.member.mapper;

import com.example.shop.member.domain.Member;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface MemberMapper {
    Member findByLoginId(@Param("loginId") String loginId);

    int insert(@Param("loginId") String loginId, @Param("passwordHash") String passwordHash,
               @Param("name") String name, @Param("email") String email, @Param("role") String role);
}
