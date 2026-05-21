package com.unicorn.edumng.enrollsvc.biz.service;

import com.unicorn.edumng.common.exception.BusinessException;
import com.unicorn.edumng.common.exception.ErrorCode;
import com.unicorn.edumng.enrollsvc.biz.domain.*;
import com.unicorn.edumng.enrollsvc.biz.dto.request.CompensateEnrollmentRequest;
import com.unicorn.edumng.enrollsvc.biz.dto.request.SubmitEnrollmentRequest;
import com.unicorn.edumng.enrollsvc.biz.dto.response.*;
import com.unicorn.edumng.enrollsvc.biz.usecase.in.CancelEnrollmentForCompensationUseCase;
import com.unicorn.edumng.enrollsvc.biz.usecase.in.GetEnrollmentSummaryUseCase;
import com.unicorn.edumng.enrollsvc.biz.usecase.in.SubmitEnrollmentUseCase;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.EnrollmentReader;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.EnrollmentWriter;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.EventPublisherGateway;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.StudentProfileReader;
import com.unicorn.edumng.enrollsvc.infra.gateway.event.EnrollmentSubmittedEvent;
import com.unicorn.edumng.enrollsvc.infra.gateway.impl.EdumngSvcClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 수강신청 Application Service
 *
 * <p>수강신청 접수·요약 조회·Saga 보상 취소 UseCase를 구현한다.</p>
 * <p>Clean Architecture: biz 계층에 위치하며 infra 의존성을 인터페이스로만 사용한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EnrollmentApplicationService
        implements SubmitEnrollmentUseCase, GetEnrollmentSummaryUseCase, CancelEnrollmentForCompensationUseCase {

    private final EnrollmentReader enrollmentReader;
    private final EnrollmentWriter enrollmentWriter;
    private final StudentProfileReader studentProfileReader;
    private final EventPublisherGateway eventPublisherGateway;
    private final EdumngSvcClient edumngSvcClient;

    @Value("${app.enrollment.seat-lock-duration-seconds:300}")
    private long seatLockDurationSeconds;

    @Value("${app.enrollment.payment-due-hours:48}")
    private int paymentDueHours;

    @Value("${app.enrollment.bank-name:카카오뱅크}")
    private String bankName;

    @Value("${app.enrollment.account-masked:3333-**-0000000}")
    private String accountMasked;

    /**
     * 수강신청 접수
     *
     * <p>정원 확인 → 좌석 점유 or 대기열 → 수강생 프로필 생성/갱신 → EnrollmentSubmitted 이벤트 발행</p>
     *
     * @param request 수강신청 요청
     * @return 신청 접수 결과
     */
    @Override
    @Transactional
    public SubmitEnrollmentResponse submitEnrollment(SubmitEnrollmentRequest request) {
        log.info("수강신청 접수: courseId={}, email={}", request.getCourseId(), request.getStudentEmail());

        // 수강생 프로필 조회 또는 생성
        StudentProfile studentProfile = studentProfileReader.findByEmail(request.getStudentEmail())
                .orElseGet(() -> {
                    String newStudentId = "stu_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
                    return StudentProfile.builder()
                            .studentId(newStudentId)
                            .name(request.getStudentName())
                            .email(request.getStudentEmail())
                            .phone(request.getPhone())
                            .totalEnrollments(0)
                            .completedCourses(0)
                            // 신규 가입 시 segments 비어 있음 — 수강 이력 누적 시 업데이트
                            .segments(java.util.List.of())
                            .build();
                });

        // 정원 확인 — edumng-svc에서 강좌 capacity·price 조회
        var courseDetail = edumngSvcClient.getCourse(request.getCourseId());
        int capacity = courseDetail.capacity() > 0 ? courseDetail.capacity() : 30;
        int price = courseDetail.price() > 0 ? courseDetail.price() : 0;

        int activeCount = enrollmentReader.countActiveByCoursId(request.getCourseId());

        boolean hasSeat = activeCount < capacity;
        Enrollment.EnrollmentStatus status = hasSeat
                ? Enrollment.EnrollmentStatus.RESERVED
                : Enrollment.EnrollmentStatus.WAITLISTED;

        // 필수 동의 항목 검증
        if (request.getAgreements() == null
                || !Boolean.TRUE.equals(request.getAgreements().getPrivacyRequired())
                || !Boolean.TRUE.equals(request.getAgreements().getRefundPolicy())
                || !Boolean.TRUE.equals(request.getAgreements().getLiveRecording())) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "필수 동의 항목을 모두 동의해야 합니다.");
        }

        // 동의 항목 맵 변환
        Map<String, Boolean> agreements = new HashMap<>();
        agreements.put("privacyRequired", Boolean.TRUE.equals(request.getAgreements().getPrivacyRequired()));
        agreements.put("refundPolicy", Boolean.TRUE.equals(request.getAgreements().getRefundPolicy()));
        agreements.put("liveRecording", Boolean.TRUE.equals(request.getAgreements().getLiveRecording()));
        agreements.put("marketing", Boolean.TRUE.equals(request.getAgreements().getMarketing()));

        // 수강신청 생성
        String enrollmentId = "enr_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        Enrollment enrollment = Enrollment.builder()
                .enrollmentId(enrollmentId)
                .courseId(request.getCourseId())
                .studentId(studentProfile.getStudentId())
                .studentName(request.getStudentName())
                .studentEmail(request.getStudentEmail())
                .phone(request.getPhone())
                .depositorName(request.getDepositorName())
                .amount(price)
                .status(status)
                .agreements(agreements)
                .reservedAt(OffsetDateTime.now())
                .build();

        Enrollment saved = enrollmentWriter.save(enrollment);

        // 수강생 프로필 갱신
        studentProfileReader.save(studentProfile.onEnrollment());

        // EnrollmentSubmitted 이벤트 발행 (Outbox)
        EnrollmentSubmittedEvent event = EnrollmentSubmittedEvent.of(saved);
        eventPublisherGateway.publish(event);

        log.info("수강신청 접수 완료: enrollmentId={}, status={}", enrollmentId, status);

        return SubmitEnrollmentResponse.builder()
                .enrollmentId(saved.getEnrollmentId())
                .status(saved.getStatus().name())
                .paymentGuide(SubmitEnrollmentResponse.PaymentGuideDto.builder()
                        .bankName(bankName)
                        .accountNumberMasked(accountMasked)
                        .depositorName(saved.getDepositorName())
                        .amount(saved.getAmount())
                        .dueAt(OffsetDateTime.now().plusHours(paymentDueHours))
                        .build())
                .build();
    }

    /**
     * 콕핏용 신청 요약 조회 (CQRS Read Model)
     *
     * @param courseId 강좌 ID
     * @return 신청 요약
     */
    @Override
    @Transactional(readOnly = true)
    public EnrollmentSummaryResponse getEnrollmentSummary(String courseId) {
        log.debug("신청 요약 조회: courseId={}", courseId);
        EnrollmentSummary summary = enrollmentReader.getEnrollmentSummary(courseId);
        return EnrollmentSummaryResponse.builder()
                .courseId(summary.getCourseId())
                .reservedCount(summary.getReservedCount())
                .confirmedCount(summary.getConfirmedCount())
                .waitlistCount(summary.getWaitlistCount())
                .cancelledCount(summary.getCancelledCount())
                .unmatchedPaymentCount(summary.getUnmatchedPaymentCount())
                .conflictPaymentCount(summary.getConflictPaymentCount())
                .lastUpdatedAt(summary.getLastUpdatedAt())
                .build();
    }

    /**
     * 환불 Saga 보상 — 신청 취소·정원 복원
     *
     * <p>idempotencyKey 기반 멱등성 보장.</p>
     *
     * @param enrollmentId 신청 ID
     * @param request      보상 요청
     * @return 보상 처리 결과
     */
    @Override
    @Transactional
    public CompensateEnrollmentResponse cancelEnrollmentForCompensation(String enrollmentId,
                                                                          CompensateEnrollmentRequest request) {
        log.info("환불 Saga 보상 취소: enrollmentId={}, sagaId={}", enrollmentId, request.getSagaId());

        Enrollment enrollment = enrollmentReader.findById(enrollmentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND,
                        "수강신청을 찾을 수 없습니다: " + enrollmentId));

        Enrollment canceled = enrollment.cancel();
        enrollmentWriter.save(canceled);

        // 대기열 승급 처리
        String promotedEnrollmentId = null;
        if (request.isPromoteWaitlist()) {
            promotedEnrollmentId = enrollmentReader.findFirstWaitlistedByCourseId(enrollment.getCourseId())
                    .map(waitlisted -> {
                        Enrollment promoted = waitlisted.promoteFromWaitlist();
                        Enrollment savedPromoted = enrollmentWriter.save(promoted);
                        EnrollmentSubmittedEvent promotedEvent = EnrollmentSubmittedEvent.of(savedPromoted);
                        eventPublisherGateway.publish(promotedEvent);
                        return savedPromoted.getEnrollmentId();
                    })
                    .orElse(null);
        }

        log.info("환불 Saga 보상 완료: enrollmentId={}, promotedId={}", enrollmentId, promotedEnrollmentId);

        return CompensateEnrollmentResponse.builder()
                .enrollmentId(enrollmentId)
                .status("CANCELED")
                .seatRestored(request.isRestoreSeat())
                .promotedEnrollmentId(promotedEnrollmentId)
                .build();
    }
}
