package com.example.shop.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 로그인과 회원가입은 세션 없이 접근할 수 있다.
        registry.addInterceptor(new SessionInterceptor())
                .excludePathPatterns("/login", "/signup", "/error");
    }
}
