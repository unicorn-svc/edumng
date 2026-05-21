package com.unicorn.edumng.enrollsvc.infra.gateway.impl;

import com.unicorn.edumng.enrollsvc.biz.domain.Enrollment;
import com.unicorn.edumng.enrollsvc.biz.domain.EnrollmentSummary;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.EnrollmentReader;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.EnrollmentWriter;
import com.unicorn.edumng.enrollsvc.infra.gateway.entity.EnrollmentEntity;
import com.unicorn.edumng.enrollsvc.infra.gateway.repository.EnrollmentJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * 수강신청 Gateway 구현체
 *
 * <p>EnrollmentReader + EnrollmentWriter 아웃바운드 포트를 JPA로 구현한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Component
@RequiredArgsConstructor
public class EnrollmentGateway implements EnrollmentReader, EnrollmentWriter {

    private final EnrollmentJpaRepository enrollmentJpaRepository;

    @Override
    public Optional<Enrollment> findById(String enrollmentId) {
        return enrollmentJpaRepository.findById(enrollmentId)
                .map(EnrollmentEntity::toDomain);
    }

    @Override
    public int countActiveByCoursId(String courseId) {
        return enrollmentJpaRepository.countActiveByCourseId(courseId);
    }

    @Override
    public Optional<Enrollment> findFirstWaitlistedByCourseId(String courseId) {
        return enrollmentJpaRepository
                .findWaitlistedByCourseIdOrderByReservedAt(courseId)
                .stream()
                .findFirst()
                .map(EnrollmentEntity::toDomain);
    }

    @Override
    public EnrollmentSummary getEnrollmentSummary(String courseId) {
        List<Object[]> rows = enrollmentJpaRepository.countByCourseIdGroupByStatus(courseId);

        int reservedCount = 0;
        int confirmedCount = 0;
        int waitlistCount = 0;
        int cancelledCount = 0;

        for (Object[] row : rows) {
            String status = (String) row[0];
            long count = (Long) row[1];
            switch (status) {
                case "RESERVED" -> reservedCount = (int) count;
                case "CONFIRMED" -> confirmedCount = (int) count;
                case "WAITLISTED" -> waitlistCount = (int) count;
                case "CANCELED" -> cancelledCount = (int) count;
                default -> { /* unknown status */ }
            }
        }

        return EnrollmentSummary.builder()
                .courseId(courseId)
                .reservedCount(reservedCount)
                .confirmedCount(confirmedCount)
                .waitlistCount(waitlistCount)
                .cancelledCount(cancelledCount)
                .unmatchedPaymentCount(0)   // PaymentMatch 집계는 별도 조회
                .conflictPaymentCount(0)
                .build();
    }

    @Override
    public List<Enrollment> findByStudentId(String studentId) {
        return enrollmentJpaRepository.findByStudentId(studentId)
                .stream()
                .map(EnrollmentEntity::toDomain)
                .toList();
    }

    @Override
    public Enrollment save(Enrollment enrollment) {
        EnrollmentEntity entity = EnrollmentEntity.fromDomain(enrollment);
        return enrollmentJpaRepository.save(entity).toDomain();
    }
}
