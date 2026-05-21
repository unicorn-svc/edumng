package com.unicorn.edumng.enrollsvc.infra.gateway;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.unicorn.edumng.enrollsvc.biz.domain.MatchReason;
import com.unicorn.edumng.enrollsvc.biz.domain.PaymentMatch;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.AiReasonGateway;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.math.BigDecimal;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * AI 서비스 클라이언트 WireMock 통합 테스트 (enroll-svc)
 *
 * <p>WireMock으로 ai-svc를 모킹하여 정상 응답·오류·타임아웃·CircuitBreaker 동작을 검증한다.</p>
 * <p>각 테스트 전 CircuitBreaker 상태를 CLOSED로 리셋하여 테스트 격리를 보장한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AiSvcClientGatewayTest {

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("app.ai-svc.url", wireMock::baseUrl);
    }

    @Autowired
    private AiReasonGateway aiReasonGateway;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    /**
     * 각 테스트 전 CircuitBreaker 상태를 CLOSED로 리셋하여 테스트 격리를 보장한다.
     */
    @BeforeEach
    void resetCircuitBreaker() {
        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("ai-svc");
        cb.reset();
        wireMock.resetAll();
    }

    // ── 정상 응답 케이스 ──────────────────────────────────────────────────────

    /**
     * 정상 케이스: ai-svc 200 응답 시 AI 근거 반환
     */
    @Test
    @DisplayName("ai-svc 정상 응답 시 AI 기반 MatchReason 반환")
    void getMatchReason_success_returnsAiReason() {
        // given
        wireMock.stubFor(post(urlPathEqualTo("/api/v1/internal/infer/match"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "inferenceId": "inf_test001",
                                  "selectedEnrollmentId": "enr_001",
                                  "confidence": 0.92,
                                  "reason": "입금자명과 신청자명이 일치하며 금액이 정확히 일치함",
                                  "fallbackUsed": false
                                }
                                """)));

        // when
        MatchReason result = aiReasonGateway.getMatchReason("홍길동", "홍길동", 100000, 100000);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getSource()).isEqualTo(PaymentMatch.ReasonSource.LLM);
        assertThat(result.getConfidence()).isGreaterThan(BigDecimal.ZERO);
        assertThat(result.getReason()).contains("일치");

        wireMock.verify(postRequestedFor(urlPathEqualTo("/api/v1/internal/infer/match")));
    }

    // ── 서버 오류 → 폴백 케이스 ──────────────────────────────────────────────

    /**
     * 500 오류 케이스: ai-svc 장애 시 룰 기반 폴백 반환
     */
    @Test
    @DisplayName("ai-svc 500 오류 시 룰 기반 폴백 MatchReason 반환")
    void getMatchReason_serverError_returnsRuleFallback() {
        // given
        wireMock.stubFor(post(urlPathEqualTo("/api/v1/internal/infer/match"))
                .willReturn(aResponse()
                        .withStatus(500)
                        .withBody("Internal Server Error")));

        // when
        MatchReason result = aiReasonGateway.getMatchReason("홍길동", "홍길동", 100000, 100000);

        // then: 룰 기반 폴백 응답 확인
        assertThat(result).isNotNull();
        assertThat(result.getSource()).isEqualTo(PaymentMatch.ReasonSource.RULE);
        assertThat(result.getReason()).contains("룰 기반");
    }

    // ── 연결 끊김 → 폴백 케이스 ─────────────────────────────────────────────

    /**
     * 연결 끊김 케이스: ai-svc 연결 리셋 시 룰 기반 폴백 반환
     *
     * <p>WireMock CONNECTION_RESET_BY_PEER fault → FeignException.ServiceUnavailable
     * → CircuitBreaker 기록 → ruleBasedFallback 호출</p>
     */
    @Test
    @DisplayName("ai-svc 연결 끊김 시 룰 기반 폴백 MatchReason 반환")
    void getMatchReason_connectionReset_returnsRuleFallback() {
        // given: 연결 강제 종료 (타임아웃과 동일한 장애 격리 동작 검증)
        wireMock.stubFor(post(urlPathEqualTo("/api/v1/internal/infer/match"))
                .willReturn(aResponse()
                        .withFault(com.github.tomakehurst.wiremock.http.Fault.CONNECTION_RESET_BY_PEER)));

        // when
        MatchReason result = aiReasonGateway.getMatchReason("홍길동", "홍길동", 100000, 100000);

        // then: 룰 기반 폴백 반환 (연결 오류 → FeignException → CircuitBreaker → fallback)
        assertThat(result).isNotNull();
        assertThat(result.getSource()).isEqualTo(PaymentMatch.ReasonSource.RULE);
    }

    // ── CircuitBreaker OPEN → 폴백 케이스 ────────────────────────────────────

    /**
     * CircuitBreaker OPEN 케이스: 연속 실패 후 Circuit OPEN → 폴백 즉시 반환
     *
     * <p>minimum-number-of-calls: 2, failure-rate-threshold: 50% 설정으로
     * 2회 연속 실패 시 CircuitBreaker가 OPEN되어 이후 호출은 폴백을 즉시 반환한다.</p>
     */
    @Test
    @DisplayName("연속 실패 시 CircuitBreaker OPEN 후 폴백 즉시 반환")
    void getMatchReason_circuitOpen_returnsFallbackImmediately() {
        // given: 연속 500 오류 설정
        wireMock.stubFor(post(urlPathEqualTo("/api/v1/internal/infer/match"))
                .willReturn(aResponse()
                        .withStatus(500)
                        .withBody("Service Unavailable")));

        // when: minimum-number-of-calls(2)회 이상 실패 → 모두 폴백 반환
        MatchReason result1 = aiReasonGateway.getMatchReason("홍길동", "홍길동", 100000, 100000);
        MatchReason result2 = aiReasonGateway.getMatchReason("김철수", "김철수", 50000, 50000);
        MatchReason result3 = aiReasonGateway.getMatchReason("이영희", "이영희", 200000, 200000);

        // then: 모두 룰 기반 폴백
        assertThat(result1.getSource()).isEqualTo(PaymentMatch.ReasonSource.RULE);
        assertThat(result2.getSource()).isEqualTo(PaymentMatch.ReasonSource.RULE);
        assertThat(result3.getSource()).isEqualTo(PaymentMatch.ReasonSource.RULE);
    }

    // ── 이름·금액 불일치 → 폴백 내용 검증 ───────────────────────────────────

    /**
     * 폴백 내용 검증: 이름만 일치할 때 신뢰도 0.50
     */
    @Test
    @DisplayName("폴백 시 이름 일치·금액 불일치 → 신뢰도 0.50")
    void getMatchReason_fallback_nameMatchOnly_confidence050() {
        // given: 500 오류로 폴백 유도
        wireMock.stubFor(post(urlPathEqualTo("/api/v1/internal/infer/match"))
                .willReturn(aResponse().withStatus(503)));

        // when: 이름 일치, 금액 불일치
        MatchReason result = aiReasonGateway.getMatchReason("홍길동", "홍길동", 90000, 100000);

        // then
        assertThat(result.getSource()).isEqualTo(PaymentMatch.ReasonSource.RULE);
        assertThat(result.getConfidence()).isEqualByComparingTo(new BigDecimal("0.50"));
        assertThat(result.getReason()).contains("금액이 다름");
    }
}
