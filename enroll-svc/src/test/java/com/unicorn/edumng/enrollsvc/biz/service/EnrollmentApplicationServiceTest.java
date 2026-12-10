package com.unicorn.edumng.enrollsvc.biz.service;

import com.unicorn.edumng.common.exception.BusinessException;
import com.unicorn.edumng.enrollsvc.biz.domain.Enrollment;
import com.unicorn.edumng.enrollsvc.biz.domain.EnrollmentSummary;
import com.unicorn.edumng.enrollsvc.biz.domain.StudentProfile;
import com.unicorn.edumng.enrollsvc.biz.dto.request.CompensateEnrollmentRequest;
import com.unicorn.edumng.enrollsvc.biz.dto.request.SubmitEnrollmentRequest;
import com.unicorn.edumng.enrollsvc.biz.dto.response.EnrollmentSummaryResponse;
import com.unicorn.edumng.enrollsvc.biz.dto.response.SubmitEnrollmentResponse;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.EnrollmentReader;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.EnrollmentWriter;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.EventPublisherGateway;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.StudentProfileReader;
import com.unicorn.edumng.enrollsvc.infra.gateway.impl.EdumngSvcClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

/**
 * EnrollmentApplicationService 단위 테스트 (Mockito)
 *
 * <p>UseCase 구현체의 비즈니스 로직을 외부 의존성 없이 검증한다.</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("EnrollmentApplicationService")
class EnrollmentApplicationServiceTest {

    @Mock EnrollmentReader enrollmentReader;
    @Mock EnrollmentWriter enrollmentWriter;
    @Mock StudentProfileReader studentProfileReader;
    @Mock EventPublisherGateway eventPublisherGateway;
    @Mock EdumngSvcClient edumngSvcClient;

    @InjectMocks
    EnrollmentApplicationService sut;

    @BeforeEach
    void injectValues() {
        ReflectionTestUtils.setField(sut, "seatLockDurationSeconds", 300L);
        ReflectionTestUtils.setField(sut, "paymentDueHours", 48);
        ReflectionTestUtils.setField(sut, "bankName", "테스트뱅크");
        ReflectionTestUtils.setField(sut, "accountMasked", "0000-**-1111111");
    }

    // ── 수강신청 접수 ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("submitEnrollment()")
    class SubmitEnrollmentTest {

        /** edumng-svc 강좌 조회 응답: 정원 30명, 수강료 79,000원 */
        @BeforeEach
        void stubCourse() {
            given(edumngSvcClient.getCourse("crs_abc123")).willReturn(new EdumngSvcClient.CourseDetailDto(
                    "crs_abc123", "inst_001", "테스트 강좌", 30, 79000, null, "PUBLISHED", null, null));
        }

        private SubmitEnrollmentRequest buildRequest() {
            SubmitEnrollmentRequest req = new SubmitEnrollmentRequest();
            ReflectionTestUtils.setField(req, "courseId", "crs_abc123");
            ReflectionTestUtils.setField(req, "studentName", "홍길동");
            ReflectionTestUtils.setField(req, "studentEmail", "hong@example.com");
            ReflectionTestUtils.setField(req, "phone", "010-1234-5678");
            ReflectionTestUtils.setField(req, "depositorName", "홍길동");
            SubmitEnrollmentRequest.AgreementsDto agreements = new SubmitEnrollmentRequest.AgreementsDto();
            ReflectionTestUtils.setField(agreements, "privacyRequired", true);
            ReflectionTestUtils.setField(agreements, "refundPolicy", true);
            ReflectionTestUtils.setField(agreements, "liveRecording", true);
            ReflectionTestUtils.setField(agreements, "marketing", false);
            ReflectionTestUtils.setField(req, "agreements", agreements);
            return req;
        }

        private Enrollment savedEnrollment(Enrollment.EnrollmentStatus status) {
            return Enrollment.builder()
                    .enrollmentId("enr_test001")
                    .courseId("crs_abc123")
                    .studentId("stu_xyz789")
                    .studentName("홍길동")
                    .studentEmail("hong@example.com")
                    .phone("010-1234-5678")
                    .depositorName("홍길동")
                    .amount(79000)
                    .status(status)
                    .reservedAt(OffsetDateTime.now())
                    .build();
        }

        @Test
        @DisplayName("좌석 여유 시 RESERVED 상태로 접수되고 이벤트가 발행된다")
        void submit_when_seat_available_returns_reserved() {
            // given
            given(studentProfileReader.findByEmail("hong@example.com")).willReturn(Optional.empty());
            given(enrollmentReader.countActiveByCoursId("crs_abc123")).willReturn(5);
            given(enrollmentWriter.save(any())).willAnswer(inv -> inv.getArgument(0));
            given(studentProfileReader.save(any())).willAnswer(inv -> inv.getArgument(0));

            // when
            SubmitEnrollmentResponse response = sut.submitEnrollment(buildRequest());

            // then
            assertThat(response.getStatus()).isEqualTo("RESERVED");
            assertThat(response.getEnrollmentId()).isNotBlank();
            assertThat(response.getPaymentGuide().getBankName()).isEqualTo("테스트뱅크");
            assertThat(response.getPaymentGuide().getAmount()).isEqualTo(79000);

            then(eventPublisherGateway).should(times(1)).publish(any());
        }

        @Test
        @DisplayName("정원 초과 시 WAITLISTED 상태로 접수된다")
        void submit_when_seat_full_returns_waitlisted() {
            // given
            given(studentProfileReader.findByEmail(anyString())).willReturn(Optional.empty());
            given(enrollmentReader.countActiveByCoursId("crs_abc123")).willReturn(30);
            given(enrollmentWriter.save(any())).willAnswer(inv -> {
                Enrollment e = inv.getArgument(0);
                return e;
            });
            given(studentProfileReader.save(any())).willAnswer(inv -> inv.getArgument(0));

            // when
            SubmitEnrollmentResponse response = sut.submitEnrollment(buildRequest());

            // then
            assertThat(response.getStatus()).isEqualTo("WAITLISTED");
        }

        @Test
        @DisplayName("기존 수강생 프로필이 있으면 새로 생성하지 않는다")
        void submit_existing_student_profile_reused() {
            // given
            StudentProfile existing = StudentProfile.builder()
                    .studentId("stu_existing")
                    .name("홍길동")
                    .email("hong@example.com")
                    .totalEnrollments(2)
                    .completedCourses(1)
                    .segments(List.of())
                    .build();
            given(studentProfileReader.findByEmail("hong@example.com")).willReturn(Optional.of(existing));
            given(enrollmentReader.countActiveByCoursId(anyString())).willReturn(0);
            given(enrollmentWriter.save(any())).willAnswer(inv -> inv.getArgument(0));
            given(studentProfileReader.save(any())).willAnswer(inv -> inv.getArgument(0));

            // when
            sut.submitEnrollment(buildRequest());

            // then: studentProfileReader.findByEmail 결과를 재사용 — 새 ID 생성 없음
            then(studentProfileReader).should(times(1)).findByEmail("hong@example.com");
        }
    }

    // ── 신청 요약 조회 ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getEnrollmentSummary()")
    class GetSummaryTest {

        @Test
        @DisplayName("강좌 ID로 신청 요약을 반환한다")
        void get_summary_returns_correct_data() {
            // given
            EnrollmentSummary summary = EnrollmentSummary.builder()
                    .courseId("crs_abc123")
                    .reservedCount(10)
                    .confirmedCount(5)
                    .waitlistCount(3)
                    .unmatchedPaymentCount(2)
                    .conflictPaymentCount(0)
                    .lastUpdatedAt(OffsetDateTime.now())
                    .build();
            given(enrollmentReader.getEnrollmentSummary("crs_abc123")).willReturn(summary);

            // when
            EnrollmentSummaryResponse response = sut.getEnrollmentSummary("crs_abc123");

            // then
            assertThat(response.getCourseId()).isEqualTo("crs_abc123");
            assertThat(response.getReservedCount()).isEqualTo(10);
            assertThat(response.getConfirmedCount()).isEqualTo(5);
            assertThat(response.getWaitlistCount()).isEqualTo(3);
        }
    }

    // ── 환불 Saga 보상 ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("cancelEnrollmentForCompensation()")
    class CompensationTest {

        private CompensateEnrollmentRequest buildCompRequest(boolean promoteWaitlist) {
            CompensateEnrollmentRequest req = new CompensateEnrollmentRequest();
            ReflectionTestUtils.setField(req, "sagaId", "saga_001");
            ReflectionTestUtils.setField(req, "idempotencyKey", "idem_001");
            ReflectionTestUtils.setField(req, "restoreSeat", true);
            ReflectionTestUtils.setField(req, "promoteWaitlist", promoteWaitlist);
            return req;
        }

        @Test
        @DisplayName("존재하는 신청을 취소하고 CANCELED 상태를 반환한다")
        void cancel_existing_enrollment_succeeds() {
            // given
            Enrollment enrollment = Enrollment.builder()
                    .enrollmentId("enr_test001")
                    .courseId("crs_abc123")
                    .studentId("stu_xyz789")
                    .studentName("홍길동")
                    .studentEmail("hong@example.com")
                    .depositorName("홍길동")
                    .amount(79000)
                    .status(Enrollment.EnrollmentStatus.RESERVED)
                    .reservedAt(OffsetDateTime.now())
                    .build();
            given(enrollmentReader.findById("enr_test001")).willReturn(Optional.of(enrollment));
            given(enrollmentWriter.save(any())).willAnswer(inv -> inv.getArgument(0));
            given(enrollmentReader.findFirstWaitlistedByCourseId("crs_abc123")).willReturn(Optional.empty());

            // when
            var response = sut.cancelEnrollmentForCompensation("enr_test001", buildCompRequest(true));

            // then
            assertThat(response.getStatus()).isEqualTo("CANCELED");
            assertThat(response.getEnrollmentId()).isEqualTo("enr_test001");
            assertThat(response.isSeatRestored()).isTrue();
        }

        @Test
        @DisplayName("대기자가 있으면 승급 처리하고 promotedEnrollmentId를 반환한다")
        void cancel_promotes_waitlisted_when_exists() {
            // given
            Enrollment reserved = Enrollment.builder()
                    .enrollmentId("enr_test001")
                    .courseId("crs_abc123")
                    .studentId("stu_xyz789")
                    .studentName("홍길동")
                    .studentEmail("hong@example.com")
                    .depositorName("홍길동")
                    .amount(79000)
                    .status(Enrollment.EnrollmentStatus.RESERVED)
                    .reservedAt(OffsetDateTime.now())
                    .build();
            Enrollment waitlisted = Enrollment.builder()
                    .enrollmentId("enr_wait001")
                    .courseId("crs_abc123")
                    .studentId("stu_wait789")
                    .studentName("김대기")
                    .studentEmail("wait@example.com")
                    .depositorName("김대기")
                    .amount(79000)
                    .status(Enrollment.EnrollmentStatus.WAITLISTED)
                    .reservedAt(OffsetDateTime.now().minusMinutes(30))
                    .build();
            given(enrollmentReader.findById("enr_test001")).willReturn(Optional.of(reserved));
            given(enrollmentWriter.save(any())).willAnswer(inv -> inv.getArgument(0));
            given(enrollmentReader.findFirstWaitlistedByCourseId("crs_abc123"))
                    .willReturn(Optional.of(waitlisted));

            // when
            var response = sut.cancelEnrollmentForCompensation("enr_test001", buildCompRequest(true));

            // then
            assertThat(response.getPromotedEnrollmentId()).isEqualTo("enr_wait001");
            then(eventPublisherGateway).should(times(1)).publish(any()); // 승급 이벤트
        }

        @Test
        @DisplayName("존재하지 않는 enrollmentId로 호출하면 BusinessException 발생")
        void cancel_not_found_throws() {
            // given
            given(enrollmentReader.findById("enr_notfound")).willReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() ->
                    sut.cancelEnrollmentForCompensation("enr_notfound", buildCompRequest(false)))
                    .isInstanceOf(BusinessException.class);

            then(enrollmentWriter).should(never()).save(any());
        }
    }
}
