package com.unicorn.edumng.enrollsvc.infra.gateway.impl;

import com.unicorn.edumng.enrollsvc.biz.domain.MatchReason;
import com.unicorn.edumng.enrollsvc.biz.domain.PaymentMatch;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.AiReasonGateway;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * AI 서비스 Feign + CircuitBreaker + Bulkhead Gateway 구현체
 *
 * <p>ai-svc POST /api/v1/internal/infer/match를 호출하여 입금 매칭 근거를 생성한다.</p>
 * <p>CircuitBreaker(ai-svc) 적용. Feign readTimeout(500ms)으로 타임아웃을 처리한다.
 * ai-svc 장애 또는 타임아웃 시 룰 기반 폴백 MatchReason을 반환한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 * @see AiReasonGateway
 * @see docs/design/ai-service-design.md
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiSvcClientGateway implements AiReasonGateway {

    private final AiInferFeignClient aiInferFeignClient;

    /**
     * ai-svc 호출로 입금 매칭 근거를 생성한다.
     *
     * <p>CircuitBreaker(ai-svc)가 적용된다.
     * Feign readTimeout(500ms) 초과 또는 오류 발생 시 {@code ruleBasedFallback}이 호출된다.</p>
     *
     * @param depositorName    입금자명
     * @param enrollmentName   신청자명
     * @param amount           입금액
     * @param enrollmentAmount 신청 금액
     * @return 매칭 근거 (AI 또는 룰 기반)
     */
    @Override
    @CircuitBreaker(name = "ai-svc", fallbackMethod = "ruleBasedFallback")
    public MatchReason getMatchReason(String depositorName, String enrollmentName,
                                      int amount, int enrollmentAmount) {
        String inferenceId = "inf_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);

        MatchInferRequest request = new MatchInferRequest(
                inferenceId,
                "system",
                500,
                new PaymentTransactionDto(
                        "tx_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12),
                        depositorName,
                        amount,
                        null,
                        null
                ),
                // ALLOW: AI 매칭은 후보의 name/amount만 사용해 confidence·reason 반환 — 후보 ID는 enroll-svc 매칭 로직에서 별도 결정
                List.of(new EnrollmentCandidateDto(
                        "enr_unknown",
                        enrollmentName,
                        depositorName,
                        enrollmentAmount
                ))
        );

        MatchInferResponse response = aiInferFeignClient.inferMatch(request);

        log.debug("[AiSvcClientGateway] AI 근거 수신: inferenceId={}, confidence={}",
                response.inferenceId(), response.confidence());

        return MatchReason.builder()
                .confidence(BigDecimal.valueOf(response.confidence()))
                .reason(response.reason())
                .source(PaymentMatch.ReasonSource.LLM)
                .build();
    }

    /**
     * ai-svc 타임아웃·장애·CircuitBreaker OPEN 시 룰 기반 폴백
     *
     * @param depositorName    입금자명
     * @param enrollmentName   신청자명
     * @param amount           입금액
     * @param enrollmentAmount 신청 금액
     * @param t                발생한 예외
     * @return 룰 기반 MatchReason
     */
    public MatchReason ruleBasedFallback(String depositorName, String enrollmentName,
                                         int amount, int enrollmentAmount, Throwable t) {
        log.warn("[AiSvcClientGateway] ai-svc 호출 실패, 룰 기반 폴백 사용. cause={}", t.getMessage());
        return MatchReason.ruleBasedFallback(depositorName, enrollmentName, amount, enrollmentAmount);
    }

    // ── Inner: Feign Client ──────────────────────────────────────────────────

    /**
     * ai-svc /api/v1/internal/infer/match Feign 클라이언트
     *
     * <p>요청/응답 필드는 ai-svc models/schemas.py의 실제 camelCase alias를 그대로 사용한다.</p>
     */
    @FeignClient(name = "ai-infer-svc", url = "${app.ai-svc.url}")
    interface AiInferFeignClient {

        /**
         * 입금 매칭 근거 생성 요청
         *
         * @param request 매칭 추론 요청 (inferenceId, transaction, candidates 포함)
         * @return 매칭 추론 응답
         */
        @PostMapping("/api/v1/internal/infer/match")
        MatchInferResponse inferMatch(@RequestBody MatchInferRequest request);
    }

    // ── Inner: Request DTOs ──────────────────────────────────────────────────

    /**
     * 입금 매칭 추론 요청 DTO
     *
     * <p>ai-svc PaymentMatchInferenceRequest 스키마와 일치한다.</p>
     */
    record MatchInferRequest(
            String inferenceId,
            String instructorId,
            int timeoutMs,
            PaymentTransactionDto transaction,
            List<EnrollmentCandidateDto> candidates
    ) {}

    /**
     * 거래내역 DTO
     *
     * <p>ai-svc PaymentTransaction 스키마와 일치한다.</p>
     */
    record PaymentTransactionDto(
            String transactionId,
            String depositorName,
            int amount,
            String memo,
            String transactedAt
    ) {}

    /**
     * 신청 후보 DTO
     *
     * <p>ai-svc EnrollmentCandidate 스키마와 일치한다.</p>
     */
    record EnrollmentCandidateDto(
            String enrollmentId,
            String studentName,
            String depositorName,
            int expectedAmount
    ) {}

    // ── Inner: Response DTOs ─────────────────────────────────────────────────

    /**
     * 입금 매칭 추론 응답 DTO
     *
     * <p>ai-svc PaymentMatchInferenceResponse 스키마와 일치한다.</p>
     */
    record MatchInferResponse(
            String inferenceId,
            String selectedEnrollmentId,
            double confidence,
            String reason,
            boolean fallbackUsed
    ) {}
}
