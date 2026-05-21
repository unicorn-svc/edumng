package com.unicorn.edumng.enrollsvc.infra.gateway.event;

import com.unicorn.edumng.common.domain.BaseDomainEvent;
import com.unicorn.edumng.enrollsvc.biz.domain.PaymentMatch;
import lombok.Getter;

/**
 * PaymentConfirmed 도메인 이벤트
 *
 * <p>입금 확정 완료 시 발행. MSK 토픽: edumng.payment.confirmed</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
public class PaymentConfirmedEvent extends BaseDomainEvent {

    public static final String EVENT_TYPE = "PaymentConfirmed";

    private final String matchId;
    private final String enrollmentId;
    private final String confirmedBy;
    private final int amount;

    private PaymentConfirmedEvent(PaymentMatch match) {
        super(match.getMatchId(), null);
        this.matchId = match.getMatchId();
        this.enrollmentId = match.getEnrollmentId();
        this.confirmedBy = match.getConfirmedBy();
        this.amount = match.getAmount();
    }

    /**
     * 입금 매칭 도메인으로부터 이벤트 생성
     *
     * @param match 확정된 입금 매칭
     * @return PaymentConfirmedEvent
     */
    public static PaymentConfirmedEvent of(PaymentMatch match) {
        return new PaymentConfirmedEvent(match);
    }

    @Override
    public String getEventType() {
        return EVENT_TYPE;
    }
}
