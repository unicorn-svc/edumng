package com.unicorn.edumng.enrollsvc.biz.domain;

import com.unicorn.edumng.common.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Enrollment 도메인 모델 단위 테스트
 *
 * <p>상태 전이 규칙과 비즈니스 규칙을 검증한다.</p>
 */
@DisplayName("Enrollment 도메인")
class EnrollmentTest {

    private static Enrollment reservedEnrollment() {
        return Enrollment.builder()
                .enrollmentId("enr_test001")
                .courseId("crs_abc123")
                .studentId("stu_xyz789")
                .studentName("홍길동")
                .studentEmail("hong@example.com")
                .phone("010-1234-5678")
                .depositorName("홍길동")
                .amount(79000)
                .status(Enrollment.EnrollmentStatus.RESERVED)
                .agreements(Map.of("privacyRequired", true, "refundPolicy", true))
                .reservedAt(OffsetDateTime.now())
                .build();
    }

    private static Enrollment waitlistedEnrollment() {
        return Enrollment.builder()
                .enrollmentId("enr_test001")
                .courseId("crs_abc123")
                .studentId("stu_xyz789")
                .studentName("홍길동")
                .studentEmail("hong@example.com")
                .phone("010-1234-5678")
                .depositorName("홍길동")
                .amount(79000)
                .status(Enrollment.EnrollmentStatus.WAITLISTED)
                .agreements(java.util.Map.of("privacyRequired", true, "refundPolicy", true))
                .reservedAt(java.time.OffsetDateTime.now())
                .build();
    }

    @Nested
    @DisplayName("confirm() — 입금 확정")
    class ConfirmTest {

        @Test
        @DisplayName("RESERVED 상태에서 CONFIRMED 전이 성공")
        void confirm_reserved_succeeds() {
            Enrollment enrollment = reservedEnrollment();

            Enrollment confirmed = enrollment.confirm();

            assertThat(confirmed.getStatus()).isEqualTo(Enrollment.EnrollmentStatus.CONFIRMED);
            assertThat(confirmed.getConfirmedAt()).isNotNull();
            assertThat(confirmed.getEnrollmentId()).isEqualTo(enrollment.getEnrollmentId());
        }

        @Test
        @DisplayName("WAITLISTED 상태에서 confirm() 호출 시 BusinessException 발생")
        void confirm_waitlisted_throws() {
            Enrollment enrollment = waitlistedEnrollment();

            assertThatThrownBy(enrollment::confirm)
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("RESERVED");
        }

        @Test
        @DisplayName("CANCELED 상태에서 confirm() 호출 시 BusinessException 발생")
        void confirm_canceled_throws() {
            Enrollment enrollment = Enrollment.builder()
                    .enrollmentId("enr_test001")
                    .courseId("crs_abc123")
                    .studentId("stu_xyz789")
                    .studentName("홍길동")
                    .studentEmail("hong@example.com")
                    .depositorName("홍길동")
                    .amount(79000)
                    .status(Enrollment.EnrollmentStatus.CANCELED)
                    .reservedAt(OffsetDateTime.now())
                    .build();

            assertThatThrownBy(enrollment::confirm)
                    .isInstanceOf(BusinessException.class);
        }
    }

    @Nested
    @DisplayName("cancel() — 보상 취소")
    class CancelTest {

        @Test
        @DisplayName("RESERVED 상태에서 CANCELED 전이 성공")
        void cancel_reserved_succeeds() {
            Enrollment enrollment = reservedEnrollment();

            Enrollment canceled = enrollment.cancel();

            assertThat(canceled.getStatus()).isEqualTo(Enrollment.EnrollmentStatus.CANCELED);
            assertThat(canceled.getCanceledAt()).isNotNull();
        }

        @Test
        @DisplayName("이미 CANCELED 상태는 멱등성 — 그대로 반환")
        void cancel_already_canceled_is_idempotent() {
            Enrollment enrollment = Enrollment.builder()
                    .enrollmentId("enr_test001")
                    .courseId("crs_abc123")
                    .studentId("stu_xyz789")
                    .studentName("홍길동")
                    .studentEmail("hong@example.com")
                    .depositorName("홍길동")
                    .amount(79000)
                    .status(Enrollment.EnrollmentStatus.CANCELED)
                    .reservedAt(OffsetDateTime.now())
                    .canceledAt(OffsetDateTime.now().minusHours(1))
                    .build();

            Enrollment result = enrollment.cancel();

            assertThat(result).isSameAs(enrollment);
        }
    }

    @Nested
    @DisplayName("promoteFromWaitlist() — 대기열 승급")
    class PromoteTest {

        @Test
        @DisplayName("WAITLISTED 상태에서 RESERVED 전이 성공")
        void promote_waitlisted_succeeds() {
            Enrollment enrollment = waitlistedEnrollment();

            Enrollment promoted = enrollment.promoteFromWaitlist();

            assertThat(promoted.getStatus()).isEqualTo(Enrollment.EnrollmentStatus.RESERVED);
            assertThat(promoted.getReservedAt()).isNotNull();
            assertThat(promoted.getConfirmedAt()).isNull();
            assertThat(promoted.getCanceledAt()).isNull();
        }

        @Test
        @DisplayName("RESERVED 상태에서 promoteFromWaitlist() 호출 시 BusinessException 발생")
        void promote_reserved_throws() {
            Enrollment enrollment = reservedEnrollment();

            assertThatThrownBy(enrollment::promoteFromWaitlist)
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("대기열");
        }
    }

    @Nested
    @DisplayName("isActive() — 활성 여부")
    class IsActiveTest {

        @Test
        @DisplayName("RESERVED 상태는 활성")
        void reserved_is_active() {
            assertThat(reservedEnrollment().isActive()).isTrue();
        }

        @Test
        @DisplayName("CONFIRMED 상태는 활성")
        void confirmed_is_active() {
            Enrollment confirmed = reservedEnrollment().confirm();
            assertThat(confirmed.isActive()).isTrue();
        }

        @Test
        @DisplayName("WAITLISTED 상태는 비활성")
        void waitlisted_is_not_active() {
            assertThat(waitlistedEnrollment().isActive()).isFalse();
        }

        @Test
        @DisplayName("CANCELED 상태는 비활성")
        void canceled_is_not_active() {
            Enrollment canceled = reservedEnrollment().cancel();
            assertThat(canceled.isActive()).isFalse();
        }
    }
}
