package com.insure.learning.insurance.api;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class SecurityHeadersFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        // TODO(student): 在 chain.doFilter 前统一设置四个响应头（包含错误响应）。
        // X-Content-Type-Options: nosniff；X-Frame-Options: DENY；
        // Content-Security-Policy: default-src 'self'；Cache-Control: no-store。
        chain.doFilter(req, res);
    }
}
