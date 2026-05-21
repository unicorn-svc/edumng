package com.unicorn.edumng.enrollsvc.biz.service;

import com.unicorn.edumng.common.exception.BusinessException;
import com.unicorn.edumng.common.exception.ErrorCode;
import com.unicorn.edumng.enrollsvc.biz.domain.*;
import com.unicorn.edumng.enrollsvc.biz.dto.request.ConfirmPaymentRequest;
import com.unicorn.edumng.enrollsvc.biz.dto.request.TransactionWebhookRequest;
import com.unicorn.edumng.enrollsvc.biz.dto.response.ConfirmPaymentResponse;
import com.unicorn.edumng.enrollsvc.biz.dto.response.PaymentMatchListResponse;
import com.unicorn.edumng.enrollsvc.biz.dto.response.WebhookAcceptedResponse;
import com.unicorn.edumng.enrollsvc.biz.usecase.in.ConfirmPaymentMatchUseCase;
import com.unicorn.edumng.enrollsvc.biz.usecase.in.ListPaymentMatchesUseCase;
import com.unicorn.edumng.enrollsvc.biz.usecase.in.ReceiveTransactionWebhookUseCase;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.*;
import com.unicorn.edumng.enrollsvc.infra.gateway.event.PaymentConfirmedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 입금 매칭·확정 Application Service
 *
 * <p>거래내역 웹훅 수신, 입금 매칭 목록 조회, 1클릭 확정 UseCase를 구현한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentApplicationService
        implements ReceiveTransactionWebhookUseCase, ListPaymentMatchesUseCase, ConfirmPaymentMatchUseCase {

    private final TransactionInboxWriter transactionInboxWriter;
    private final PaymentMatchReader paymentMatchReader;
    private final PaymentMatchWriter paymentMatchWriter;
    private final EnrollmentReader enrollmentReader;
    private final EnrollmentWriter enrollmentWriter;
    private final AiReasonGateway aiReasonGateway;
    private final EventPublisherGateway eventPublisherGateway;

    @Value("${app.webhook.bank-signature-secret:}")
    private String bankSignatureSecret;

    /**
     * 거래내역 Gateway 웹훅 수신
     *
     * <p>서명 검증 → Inbox 저장(멱등성) → 매칭 후보 생성 → AI 근거 요청</p>
     *
     * @param request   웹훅 요청
     * @param signature X-Webhook-Signature 헤더
     * @return 웹훅 접수 결과
     */
    @Override
    @Transactional
    public WebhookAcceptedResponse receiveTransactionWebhook(TransactionWebhookRequest request, String signature) {
        log.info("거래내역 웹훅 수신: providerTxId={}", request.getProviderTransactionId());

        // 서명 검증
        boolean signatureValid = verifyWebhookSignature(request, signature);
        if (!signatureValid) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "웹훅 서명 검증 실패");
        }

        // 멱등성 확인
        return transactionInboxWriter.findByProviderTransactionId(request.getProviderTransactionId())
                .map(existing -> {
                    log.info("중복 웹훅 — 멱등성 처리: providerTxId={}", request.getProviderTransactionId());
                    return WebhookAcceptedResponse.builder()
                            .inboxId(existing.getInboxId())
                            .accepted(true)
                            .build();
                })
                .orElseGet(() -> processNewTransaction(request, signatureValid));
    }

    private WebhookAcceptedResponse processNewTransaction(TransactionWebhookRequest request,
                                                           boolean signatureValid) {
        String inboxId = "ibx_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        TransactionInbox inbox = TransactionInbox.builder()
                .inboxId(inboxId)
                .providerTransactionId(request.getProviderTransactionId())
                .bankCode(request.getBankCode())
                .accountNoMasked(request.getAccountNoMasked())
                .depositorName(request.getDepositorName())
                .amount(request.getAmount())
                .memo(request.getMemo())
                .transactedAt(request.getTransactedAt())
                .signatureValid(signatureValid)
                .processed(false)
                .payloadJson(java.util.Map.of(
                        "providerTransactionId", request.getProviderTransactionId(),
                        "amount", request.getAmount()
                ))
                .receivedAt(OffsetDateTime.now())
                .build();

        TransactionInbox saved = transactionInboxWriter.save(inbox);

        // 비동기적으로 매칭 후보 생성 (동일 트랜잭션)
        createPaymentMatchCandidates(request);

        transactionInboxWriter.save(saved.markProcessed());

        return WebhookAcceptedResponse.builder()
                .inboxId(inboxId)
                .accepted(true)
                .build();
    }

    private void createPaymentMatchCandidates(TransactionWebhookRequest request) {
        // RESERVED 상태의 신청 중 입금자명 또는 금액 유사한 후보 생성
        // 실제 매칭 로직: AI 근거 요청 + 룰 기반 폴백
        String matchId = "mtc_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);

        MatchReason reason = aiReasonGateway.getMatchReason(
                request.getDepositorName(),
                request.getDepositorName(),
                request.getAmount(),
                request.getAmount()
        );

        PaymentMatch match = PaymentMatch.builder()
                .matchId(matchId)
                .enrollmentId(null) // 매칭 결과에서 설정
                .transactionId(request.getProviderTransactionId())
                .depositorName(request.getDepositorName())
                .amount(request.getAmount())
                .confidence(reason.getConfidence())
                .reason(reason.getReason())
                .reasonSource(reason.getSource())
                .status(PaymentMatch.MatchStatus.MATCHED)
                .build();

        paymentMatchWriter.save(match);
        log.debug("매칭 후보 생성: matchId={}, confidence={}", matchId, reason.getConfidence());
    }

    /**
     * 입금 매칭 후보 목록 조회
     *
     * @param courseId 강좌 ID
     * @param status   상태 필터
     * @return 매칭 목록
     */
    @Override
    @Transactional(readOnly = true)
    public PaymentMatchListResponse listPaymentMatches(String courseId, String status) {
        log.debug("매칭 목록 조회: courseId={}, status={}", courseId, status);
        List<PaymentMatch> matches = paymentMatchReader.findByCourseId(courseId, status);

        List<PaymentMatchListResponse.PaymentMatchDto> items = matches.stream()
                .map(m -> PaymentMatchListResponse.PaymentMatchDto.builder()
                        .matchId(m.getMatchId())
                        .enrollmentId(m.getEnrollmentId())
                        .studentName(m.getDepositorName())
                        .depositorName(m.getDepositorName())
                        .amount(m.getAmount())
                        .confidence(m.getConfidence())
                        .reason(m.getReason())
                        .status(m.getStatus().name())
                        .confirmedAt(m.getConfirmedAt())
                        .build())
                .collect(Collectors.toList());

        return PaymentMatchListResponse.builder().items(items).build();
    }

    /**
     * 입금 매칭 1클릭 확정
     *
     * <p>CONFIRMED 상태 전이 → PaymentConfirmed 이벤트 발행 → 신청 상태 CONFIRMED 갱신</p>
     *
     * @param matchId 매칭 ID
     * @param request 확정 요청
     * @return 확정 결과
     */
    @Override
    @Transactional
    public ConfirmPaymentResponse confirmPaymentMatch(String matchId, ConfirmPaymentRequest request) {
        log.info("입금 확정: matchId={}, instructorId={}", matchId, request.getInstructorId());

        PaymentMatch match = paymentMatchReader.findById(matchId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND,
                        "매칭 후보를 찾을 수 없습니다: " + matchId));

        PaymentMatch confirmed = match.confirm(request.getInstructorId());
        paymentMatchWriter.save(confirmed);

        // 연결된 신청 상태 CONFIRMED 갱신
        if (confirmed.getEnrollmentId() != null) {
            enrollmentReader.findById(confirmed.getEnrollmentId()).ifPresent(enrollment -> {
                Enrollment confirmedEnrollment = enrollment.confirm();
                enrollmentWriter.save(confirmedEnrollment);
            });
        }

        // PaymentConfirmed 이벤트 발행 (Outbox)
        PaymentConfirmedEvent event = PaymentConfirmedEvent.of(confirmed);
        eventPublisherGateway.publish(event);

        log.info("입금 확정 완료: matchId={}", matchId);

        return ConfirmPaymentResponse.builder()
                .matchId(confirmed.getMatchId())
                .enrollmentId(confirmed.getEnrollmentId())
                .status(confirmed.getStatus().name())
                .receiptQueued(true)
                .confirmedAt(confirmed.getConfirmedAt())
                .build();
    }

    /**
     * HMAC-SHA256 웹훅 서명 검증
     */
    private boolean verifyWebhookSignature(TransactionWebhookRequest request, String signature) {
        if (bankSignatureSecret == null || bankSignatureSecret.isBlank()) {
            log.warn("웹훅 서명 시크릿 미설정 — 서명 검증 건너뜀 (개발 환경)");
            return true;
        }
        if (signature == null || !signature.startsWith("sha256=")) {
            return false;
        }
        try {
            String payload = request.getProviderTransactionId() + ":" + request.getAmount();
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(bankSignatureSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            String expected = "sha256=" + HexFormat.of().formatHex(hash);
            return expected.equals(signature);
        } catch (Exception e) {
            log.error("웹훅 서명 검증 오류", e);
            return false;
        }
    }
}
