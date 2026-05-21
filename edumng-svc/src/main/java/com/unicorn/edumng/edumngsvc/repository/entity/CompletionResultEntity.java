package com.unicorn.edumng.edumngsvc.repository.entity;

import com.unicorn.edumng.edumngsvc.domain.CompletionResult;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 수료 결과 JPA 엔티티
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Entity
@Table(name = "completion_result", schema = "edumng_svc")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompletionResultEntity {

    @Id
    @Column(name = "completion_id", length = 40)
    private String completionId;

    @Column(name = "course_id", length = 40, nullable = false)
    private String courseId;

    @Column(name = "student_id", length = 40, nullable = false)
    private String studentId;

    @Column(name = "status", length = 20, nullable = false)
    private String status;

    @Column(name = "attendance_rate", precision = 5, scale = 4, nullable = false)
    private BigDecimal attendanceRate;

    @Column(name = "certificate_job_id", length = 80)
    private String certificateJobId;

    @Column(name = "calculated_at", nullable = false)
    private OffsetDateTime calculatedAt;

    /**
     * 도메인 객체로 변환
     */
    public CompletionResult toDomain() {
        return CompletionResult.builder()
                .completionId(completionId)
                .courseId(courseId)
                .studentId(studentId)
                .status(status)
                .attendanceRate(attendanceRate)
                .certificateJobId(certificateJobId)
                .calculatedAt(calculatedAt)
                .build();
    }

    /**
     * 도메인 객체에서 엔티티 생성
     */
    public static CompletionResultEntity fromDomain(CompletionResult domain) {
        return CompletionResultEntity.builder()
                .completionId(domain.getCompletionId())
                .courseId(domain.getCourseId())
                .studentId(domain.getStudentId())
                .status(domain.getStatus())
                .attendanceRate(domain.getAttendanceRate())
                .certificateJobId(domain.getCertificateJobId())
                .calculatedAt(domain.getCalculatedAt())
                .build();
    }
}
