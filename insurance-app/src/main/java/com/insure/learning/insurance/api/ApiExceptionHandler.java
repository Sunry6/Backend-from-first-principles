package com.insure.learning.insurance.api;

import com.insure.learning.insurance.domain.*;
import org.springframework.core.annotation.Order;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
@Order(-1) // 优先于 Boot 自动配置的 ProblemDetail Advice（order=0），保留本项目的 422 语义。
public class ApiExceptionHandler {
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail malformed(HttpMessageNotReadableException ignored) {
        return problem(HttpStatus.BAD_REQUEST, "请求 JSON 格式无效", "MALFORMED_JSON");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validation(MethodArgumentNotValidException ignored) {
        // 不回显 rejectedValue，防止将以后新增的个人信息带进错误响应。
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "请求字段未通过校验", "VALIDATION_FAILED");
    }

    @ExceptionHandler(MissingIdempotencyKeyException.class)
    ProblemDetail missing(MissingIdempotencyKeyException ignored) {
        return problem(HttpStatus.BAD_REQUEST, "必须提供非空 Idempotency-Key", "MISSING_IDEMPOTENCY_KEY");
    }

    @ExceptionHandler(IdempotencyConflictException.class)
    ProblemDetail conflict(IdempotencyConflictException ignored) {
        return problem(HttpStatus.CONFLICT, "同一幂等键不能提交不同内容", "IDEMPOTENCY_CONFLICT");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail domain(IllegalArgumentException ignored) {
        return problem(HttpStatus.BAD_REQUEST, "请求不符合领域规则", "DOMAIN_RULE_VIOLATION");
    }

    private ProblemDetail problem(HttpStatus status, String detail, String code) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);
        return problem;
    }
}
