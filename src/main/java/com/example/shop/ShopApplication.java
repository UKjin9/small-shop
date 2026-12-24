package com.example.shop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

// main에서 Spring Boot를 시작하면 이 패키지 아래의 컨트롤러와 서비스가 자동으로 등록된다.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class ShopApplication {
    public static void main(String[] args) {
        SpringApplication.run(ShopApplication.class, args);
    }
}
