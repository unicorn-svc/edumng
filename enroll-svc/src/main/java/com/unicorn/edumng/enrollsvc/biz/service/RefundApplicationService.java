package com.unicorn.edumng.enrollsvc.biz.service;

import com.unicorn.edumng.common.exception.BusinessException;
import com.unicorn.edumng.common.exception.ErrorCode;
import com.unicorn.edumng.enrollsvc.biz.domain.Enrollment;
import com.unicorn.edumng.enrollsvc.biz.domain.Refund;
import com.unicorn.edumng.enrollsvc.biz.dto.request.RefundRequest;
import com.unicorn.edumng.enrollsvc.biz.dto.response.RefundResponse;
import com.unicorn.edumng.enrollsvc.biz.usecase.in.RequestRefundUseCase;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.EnrollmentReader;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.EventPublisherGateway;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.RefundWriter;
import com.unicorn.edumng.enrollsvc.infra.gateway.event.RefundRequestedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * 환불·청약철회 Application Service
 *
 * <p>환불 요청 접수 UseCase를 구현한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RefundApplicationService implements RequestRefundUseCase {

    private final EnrollmentReader enrollmentReader;
    private final RefundWriter refundWriter;
    private final EventPublisherGateway eventPublisherGateway;

    /**
     * 환불·청약철회 요청 접수
     *
     * <p>신청 조회 → 환불 정책 계산 → 환불 저장 → RefundRequested 이벤트 발행</p>
     *
     * @param request 환불 요청
     * @return 환불 접수 결과
     */
    @Override
    @Transactional
    public RefundResponse requestRefund(RefundRequest request) {
        log.info("환불 요청: enrollmentId={}, type={}", request.getEnrollmentId(), request.getRequesterType());

        Enrollment enrollment = enrollmentReader.findById(request.getEnrollmentId())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND,
                        "수강신청을 찾을 수 없습니다: " + request.getEnrollmentId()));

        if (!enrollment.isActive()) {
            throw new BusinessException(ErrorCode.CONFLICT,
                    "활성 상태의 신청만 환불 요청할 수 있습니다. 현재 상태: " + enrollment.getStatus());
        }

        // 환불 정책 판정 (강좌 시작일은 edumng-svc 소유 — 현재 시점 기준 전액 환불 처리)
        int refundableAmount = enrollment.getAmount();
        String policyReason = "강의 시작 전 청약철회 가능 기간";

        String refundId = "ref_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        Refund refund = Refund.builder()
                .refundId(refundId)
                .enrollmentId(request.getEnrollmentId())
                .requesterType(Refund.RequesterType.valueOf(request.getRequesterType()))
                .reasonCode(request.getReasonCode())
                .reasonText(request.getReasonText())
                .refundableAmount(refundableAmount)
                .policyReason(policyReason)
                .status(Refund.RefundStatus.ACCEPTED)
                .requestedAt(OffsetDateTime.now())
                .build();

        Refund saved = refundWriter.save(refund);

        // RefundRequested 이벤트 발행 (Outbox → Saga 시작 트리거)
        RefundRequestedEvent event = RefundRequestedEvent.of(saved, enrollment.getCourseId());
        eventPublisherGateway.publish(event);

        log.info("환불 요청 접수 완료: refundId={}", refundId);

        return RefundResponse.builder()
                .refundId(saved.getRefundId())
                .status(saved.getStatus().name())
                .refundableAmount(saved.getRefundableAmount())
                .policyReason(saved.getPolicyReason())
                .build();
    }
}
