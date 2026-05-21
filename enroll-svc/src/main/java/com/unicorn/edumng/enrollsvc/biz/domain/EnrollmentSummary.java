package com.unicorn.edumng.enrollsvc.biz.domain;

import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;

/**
 * 콕핏용 신청·입금·확정 요약 도메인 모델
 *
 * <p>CQRS Read Model: enroll-svc의 콕핏 조회 전용 집계 데이터.</p>
 * <p>Outbox 이벤트 기반으로 갱신되며 60초 이내 갱신 SLA를 가진다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class EnrollmentSummary {

    /** 강좌 ID */
    private String courseId;

    /** 예약(RESERVED) 신청 수 */
    private int reservedCount;

    /** 확정(CONFIRMED) 신청 수 */
    private int confirmedCount;

    /** 대기(WAITLISTED) 신청 수 */
    private int waitlistCount;

    /** 취소(CANCELED) 신청 수 */
    private int cancelledCount;

    /** 미매칭 입금 수 */
    private int unmatchedPaymentCount;

    /** 충돌 입금 수 */
    private int conflictPaymentCount;

    /** 마지막 갱신 시각 */
    private OffsetDateTime lastUpdatedAt;
}
