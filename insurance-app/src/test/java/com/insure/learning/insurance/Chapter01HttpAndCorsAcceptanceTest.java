package com.insure.learning.insurance;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 教学假设：合成产品、申请人、日期；验收测试有意为 Red，请实现三个 TODO 文件。 */
@Tag("student-exercise")
@SpringBootTest
@AutoConfigureMockMvc
@Import(Chapter01HttpAndCorsAcceptanceTest.FixedClock.class)
class Chapter01HttpAndCorsAcceptanceTest {
    private static final String URL = "/api/v1/applications";
    private static final String VALID = """
            {"planCode":"HEALTH_BASIC","sumInsured":123456.78,
             "effectiveDate":"2027-01-01","applicantCode":"SYNTHETIC-001"}
            """;
    private final MockMvc mvc;
    @Autowired Chapter01HttpAndCorsAcceptanceTest(MockMvc mvc) { this.mvc = mvc; }

    @TestConfiguration(proxyBeanMethods = false)
    static class FixedClock {
        @Bean @Primary Clock acceptanceClock() {
            return Clock.fixed(Instant.parse("2026-12-28T00:00:00Z"), ZoneOffset.UTC);
        }
    }

    private MockHttpServletRequestBuilder submission(String key, String body) {
        var request = post(URL).contentType(MediaType.APPLICATION_JSON).content(body);
        return key == null ? request : request.header("Idempotency-Key", key);
    }

    @Test void validSubmissionCreatesApplicationAndLocation() throws Exception {
        var result = mvc.perform(submission("create-001", VALID))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith(URL + "/APP-")))
                .andExpect(jsonPath("$.applicationNo", startsWith("APP-")))
                .andExpect(jsonPath("$.planCode").value("HEALTH_BASIC"))
                .andExpect(jsonPath("$.sumInsured", equalTo(new BigDecimal("123456.78")), BigDecimal.class))
                .andExpect(jsonPath("$.currency").value("CNY"))
                .andExpect(jsonPath("$.effectiveDate").value("2027-01-01"))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.createdAt").value("2026-12-28T00:00:00Z"))
                .andReturn();
        var location = result.getResponse().getHeader("Location");
        assertThat(result.getResponse().getContentAsString()).contains(location.substring(URL.length() + 1));
    }

    @Test void malformedJsonIs400ProblemDetail() throws Exception {
        mvc.perform(submission("malformed", "{broken"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("MALFORMED_JSON"))
                .andExpect(jsonPath("$.stackTrace").doesNotExist());
    }

    @Test void invalidAmountIs422ProblemDetailWithoutLeakedValues() throws Exception {
        mvc.perform(submission("invalid-amount", VALID.replace("123456.78", "9999.99")))
                .andExpect(status().is(422))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.stackTrace").doesNotExist())
                .andExpect(content().string(not(containsString("SYNTHETIC-001"))));
    }

    @Test void blankPlanCodeIs422() throws Exception {
        mvc.perform(submission("invalid-plan", VALID.replace("HEALTH_BASIC", " ")))
                .andExpect(status().is(422));
    }

    @Test void missingIdempotencyKeyIs400() throws Exception {
        mvc.perform(submission(null, VALID)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MISSING_IDEMPOTENCY_KEY"));
    }

    @Test void blankIdempotencyKeyIs400() throws Exception {
        mvc.perform(submission("   ", VALID)).andExpect(status().isBadRequest());
    }

    @Test void identicalRetryReturnsSameApplicationWithoutDuplicate() throws Exception {
        String original = mvc.perform(submission("replay-001", VALID)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String replay = mvc.perform(submission("replay-001", VALID)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(replay).isEqualTo(original); // 包含相同单号、创建时刻和全部业务字段。
    }

    @Test void changedPayloadWithSameKeyIs409() throws Exception {
        mvc.perform(submission("conflict-001", VALID)).andExpect(status().isCreated());
        mvc.perform(submission("conflict-001", VALID.replace("123456.78", "200000.00")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_CONFLICT"));
    }

    @Test void allowedOriginPreflightSucceeds() throws Exception {
        mvc.perform(options(URL).header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Content-Type, Idempotency-Key"))
                .andExpect(status().is2xxSuccessful())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().string("Access-Control-Allow-Methods", containsString("POST")))
                .andExpect(header().string("Access-Control-Allow-Headers", containsStringIgnoringCase("Idempotency-Key")))
                .andExpect(header().string("Access-Control-Allow-Headers", containsStringIgnoringCase("Content-Type")))
                .andExpect(header().string("Access-Control-Max-Age", "86400"));
    }

    @Test void disallowedOriginIsRejected() throws Exception {
        mvc.perform(options(URL).header("Origin", "https://evil.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test void errorsAlsoHaveSecurityHeaders() throws Exception {
        mvc.perform(submission("headers", "{broken"))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Content-Security-Policy", "default-src 'self'"))
                .andExpect(header().string("Cache-Control", "no-store"));
    }
}
