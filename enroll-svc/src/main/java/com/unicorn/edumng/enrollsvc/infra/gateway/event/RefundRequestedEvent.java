package com.unicorn.edumng.enrollsvc.infra.gateway.event;

import com.unicorn.edumng.common.domain.BaseDomainEvent;
import com.unicorn.edumng.enrollsvc.biz.domain.Refund;
import lombok.Getter;

/**
 * RefundRequested 도메인 이벤트
 *
 * <p>환불 요청 접수 시 발행. MSK 토픽: edumng.refund.requested</p>
 * <p>edumng-svc의 환불 Saga를 트리거한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
public class RefundRequestedEvent extends BaseDomainEvent {

    public static final String EVENT_TYPE = "RefundRequested";

    private final String refundId;
    private final String enrollmentId;
    private final String courseId;
    private final String requesterType;
    private final String reasonCode;
    private final int refundableAmount;

    private RefundRequestedEvent(Refund refund, String courseId) {
        super(refund.getRefundId(), null);
        this.refundId = refund.getRefundId();
        this.enrollmentId = refund.getEnrollmentId();
        this.courseId = courseId;
        this.requesterType = refund.getRequesterType().name();
        this.reasonCode = refund.getReasonCode();
        this.refundableAmount = refund.getRefundableAmount();
    }

    /**
     * 환불 도메인으로부터 이벤트 생성
     *
     * @param refund   환불
     * @param courseId 강좌 ID
     * @return RefundRequestedEvent
     */
    public static RefundRequestedEvent of(Refund refund, String courseId) {
        return new RefundRequestedEvent(refund, courseId);
    }

    @Override
    public String getEventType() {
        return EVENT_TYPE;
    }
}
