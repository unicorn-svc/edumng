package com.unicorn.edumng.enrollsvc.biz.domain;

import com.unicorn.edumng.common.exception.BusinessException;
import com.unicorn.edumng.common.exception.ErrorCode;
import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * 수강신청 도메인 모델
 *
 * <p>수강생의 강좌 신청 상태와 비즈니스 규칙을 캡슐화한다.</p>
 * <p>상태 전이: RESERVED → CONFIRMED, WAITLISTED → RESERVED → CONFIRMED, CANCELED</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class Enrollment {

    /** 신청 ID */
    private String enrollmentId;

    /** 강좌 ID (edumng-svc 소유) */
    private String courseId;

    /** 수강생 ID */
    private String studentId;

    /** 신청자명 */
    private String studentName;

    /** 신청자 이메일 */
    private String studentEmail;

    /** 휴대폰 번호 */
    private String phone;

    /** 입금자명 */
    private String depositorName;

    /** 입금 예정 금액 */
    private int amount;

    /** 신청 상태 */
    private EnrollmentStatus status;

    /** 동의 항목 */
    private Map<String, Boolean> agreements;

    /** 좌석 점유 시각 */
    private OffsetDateTime reservedAt;

    /** 입금 확정 시각 */
    private OffsetDateTime confirmedAt;

    /** 취소 시각 */
    private OffsetDateTime canceledAt;

    /**
     * 신청 상태 열거형
     */
    public enum EnrollmentStatus {
        RESERVED, WAITLISTED, CONFIRMED, CANCELED
    }

    /**
     * 입금 확정 처리
     *
     * <p>RESERVED 상태에서만 CONFIRMED 전이 가능하다.</p>
     *
     * @throws BusinessException 상태 전이 불가 시
     */
    public Enrollment confirm() {
        if (this.status != EnrollmentStatus.RESERVED) {
            throw new BusinessException(ErrorCode.CONFLICT,
                    "RESERVED 상태의 신청만 확정할 수 있습니다. 현재 상태: " + this.status);
        }
        return Enrollment.builder()
                .enrollmentId(this.enrollmentId)
                .courseId(this.courseId)
                .studentId(this.studentId)
                .studentName(this.studentName)
                .studentEmail(this.studentEmail)
                .phone(this.phone)
                .depositorName(this.depositorName)
                .amount(this.amount)
                .status(EnrollmentStatus.CONFIRMED)
                .agreements(this.agreements)
                .reservedAt(this.reservedAt)
                .confirmedAt(OffsetDateTime.now())
                .canceledAt(this.canceledAt)
                .build();
    }

    /**
     * 신청 취소·보상 처리
     *
     * <p>환불 Saga 보상 단계에서 호출된다. CANCELED 상태는 멱등성을 위해 그대로 반환.</p>
     *
     * @return 취소 상태의 Enrollment
     */
    public Enrollment cancel() {
        if (this.status == EnrollmentStatus.CANCELED) {
            return this;
        }
        return Enrollment.builder()
                .enrollmentId(this.enrollmentId)
                .courseId(this.courseId)
                .studentId(this.studentId)
                .studentName(this.studentName)
                .studentEmail(this.studentEmail)
                .phone(this.phone)
                .depositorName(this.depositorName)
                .amount(this.amount)
                .status(EnrollmentStatus.CANCELED)
                .agreements(this.agreements)
                .reservedAt(this.reservedAt)
                .confirmedAt(this.confirmedAt)
                .canceledAt(OffsetDateTime.now())
                .build();
    }

    /**
     * 대기열에서 정규 좌석으로 승급
     *
     * @return RESERVED 상태의 Enrollment
     * @throws BusinessException WAITLISTED 상태가 아닌 경우
     */
    public Enrollment promoteFromWaitlist() {
        if (this.status != EnrollmentStatus.WAITLISTED) {
            throw new BusinessException(ErrorCode.CONFLICT,
                    "대기열 상태의 신청만 승급할 수 있습니다. 현재 상태: " + this.status);
        }
        return Enrollment.builder()
                .enrollmentId(this.enrollmentId)
                .courseId(this.courseId)
                .studentId(this.studentId)
                .studentName(this.studentName)
                .studentEmail(this.studentEmail)
                .phone(this.phone)
                .depositorName(this.depositorName)
                .amount(this.amount)
                .status(EnrollmentStatus.RESERVED)
                .agreements(this.agreements)
                .reservedAt(OffsetDateTime.now())
                .confirmedAt(null)
                .canceledAt(null)
                .build();
    }

    /**
     * 활성 신청 여부 확인 (RESERVED 또는 CONFIRMED)
     */
    public boolean isActive() {
        return this.status == EnrollmentStatus.RESERVED
                || this.status == EnrollmentStatus.CONFIRMED;
    }
}
