package com.unicorn.edumng.enrollsvc.infra.gateway.entity;

import com.unicorn.edumng.common.entity.BaseTimeEntity;
import com.unicorn.edumng.enrollsvc.biz.domain.Enrollment;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.OffsetDateTime;
import java.util.Map;

/**
 * 수강신청 JPA 엔티티
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Entity
@Table(name = "enrollment", schema = "enroll_svc",
        indexes = {
                @Index(name = "idx_enrollment_course_status", columnList = "course_id, status"),
                @Index(name = "idx_enrollment_student", columnList = "student_id")
        })
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnrollmentEntity extends BaseTimeEntity {

    @Id
    @Column(name = "enrollment_id", length = 40)
    private String enrollmentId;

    @Column(name = "course_id", length = 40, nullable = false)
    private String courseId;

    @Column(name = "student_id", length = 40, nullable = false)
    private String studentId;

    @Column(name = "student_name", length = 80, nullable = false)
    private String studentName;

    @Column(name = "student_email", length = 255, nullable = false)
    private String studentEmail;

    @Column(name = "phone", length = 30)
    private String phone;

    @Column(name = "depositor_name", length = 80, nullable = false)
    private String depositorName;

    @Column(name = "amount", nullable = false)
    private int amount;

    @Column(name = "status", length = 20, nullable = false)
    private String status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "agreements", columnDefinition = "jsonb", nullable = false)
    private Map<String, Boolean> agreements;

    @Column(name = "reserved_at", nullable = false)
    private OffsetDateTime reservedAt;

    @Column(name = "confirmed_at")
    private OffsetDateTime confirmedAt;

    @Column(name = "canceled_at")
    private OffsetDateTime canceledAt;

    /**
     * 도메인 모델로 변환
     *
     * @return Enrollment 도메인
     */
    public Enrollment toDomain() {
        return Enrollment.builder()
                .enrollmentId(enrollmentId)
                .courseId(courseId)
                .studentId(studentId)
                .studentName(studentName)
                .studentEmail(studentEmail)
                .phone(phone)
                .depositorName(depositorName)
                .amount(amount)
                .status(Enrollment.EnrollmentStatus.valueOf(status))
                .agreements(agreements)
                .reservedAt(reservedAt)
                .confirmedAt(confirmedAt)
                .canceledAt(canceledAt)
                .build();
    }

    /**
     * 도메인 모델로부터 엔티티 생성
     *
     * @param domain Enrollment 도메인
     * @return EnrollmentEntity
     */
    public static EnrollmentEntity fromDomain(Enrollment domain) {
        return EnrollmentEntity.builder()
                .enrollmentId(domain.getEnrollmentId())
                .courseId(domain.getCourseId())
                .studentId(domain.getStudentId())
                .studentName(domain.getStudentName())
                .studentEmail(domain.getStudentEmail())
                .phone(domain.getPhone())
                .depositorName(domain.getDepositorName())
                .amount(domain.getAmount())
                .status(domain.getStatus().name())
                .agreements(domain.getAgreements())
                .reservedAt(domain.getReservedAt())
                .confirmedAt(domain.getConfirmedAt())
                .canceledAt(domain.getCanceledAt())
                .build();
    }
}
