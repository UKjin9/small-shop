package com.example.shop.product.dto.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ProductReqDto {
    @NotBlank(message = "상품명을 입력해 주세요.")
    private String productName;

    private String description;

    @NotNull(message = "가격을 입력해 주세요.")
    @Positive(message = "가격은 1원 이상이어야 합니다.")
    private Integer price;

    @NotNull(message = "재고를 입력해 주세요.")
    @PositiveOrZero(message = "재고는 0개 이상이어야 합니다.")
    private Integer stock;

    // 글자 수 검사는 저장하는 상품명을 기준으로 한다.
    @Size(max = 100, message = "상품명은 100자 이내로 입력해 주세요.")
    public String getProductName() {
        return productName == null ? null : productName.strip();
    }
}
