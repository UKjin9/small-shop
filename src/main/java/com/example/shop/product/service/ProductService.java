package com.example.shop.product.service;

import com.example.shop.product.domain.Product;
import com.example.shop.product.mapper.ProductMapper;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductMapper mapper;

    public List<ProductMapper.Summary> findAll() {
        return mapper.findAll();
    }

    public List<Product> findBySeller(String loginId) {
        return mapper.findBySeller(loginId);
    }

    public Product findById(long id) {
        return mapper.findById(id);
    }

    // 성공하면 null, 입력 오류가 있으면 화면에 보여 줄 문구를 반환한다.
    public String register(String loginId, Map<String, String> form) {
        String name = form.getOrDefault("productName", "").strip();
        String error = "상품명과 가격(1원 이상), 재고(0개 이상)를 확인해 주세요.";
        int price;
        int stock;
        try {
            price = Integer.parseInt(form.get("price"));
            stock = Integer.parseInt(form.get("stock"));
        } catch (NumberFormatException e) {
            return error;
        }
        if (name.isBlank() || name.length() > 100 || price <= 0 || stock < 0) return error;

        // 판매자 아이디는 세션에서 받은 값만 사용한다.
        int rows = mapper.insert(Map.of("loginId", loginId, "productName", name,
                "description", form.getOrDefault("description", ""), "price", price, "stock", stock));
        return rows == 1 ? null : "판매자 정보를 확인할 수 없습니다. 다시 로그인해 주세요.";
    }
}
