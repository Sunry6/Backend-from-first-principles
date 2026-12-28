package com.insure.learning.insurance.api;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.*;

@Configuration
public class CorsConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // TODO(student): /** 路径仅允许 http://localhost:5173；maxAge(86400)。
        // 方法 GET, POST, PUT, PATCH, DELETE, OPTIONS；
        // 请求头 Content-Type, Authorization, Idempotency-Key；不要使用通配源。
        // 本章没有 Spring Security；后续引入时需在认证之前集成 CORS。
    }
}
