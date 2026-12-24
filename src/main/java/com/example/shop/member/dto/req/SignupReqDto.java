package com.example.shop.member.dto.req;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class SignupReqDto {
    @Size(max = 50, message = "아이디를 50자 이내로 입력해 주세요.")
    @NotBlank(message = "아이디를 입력해 주세요.")
    private String loginId;

    @NotBlank(message = "비밀번호를 입력해 주세요.")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    @NotBlank(message = "이름을 입력해 주세요.")
    @Size(max = 50, message = "이름을 50자 이내로 입력해 주세요.")
    private String name;

    @NotBlank(message = "이메일을 입력해 주세요.")
    @Size(max = 100, message = "이메일을 100자 이내로 입력해 주세요.")
    @Email(regexp = "[a-zA-Z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-zA-Z0-9.-]+", message = "올바른 이메일 주소를 입력해 주세요.")
    private String email;

    @NotNull(message = "구매자 또는 판매자를 선택해 주세요.")
    @Pattern(regexp = "BUYER|SELLER", message = "구매자 또는 판매자를 선택해 주세요.")
    private String role;
}
