package com.unicorn.edumng.enrollsvc.infra.gateway.entity;

import com.unicorn.edumng.common.entity.BaseTimeEntity;
import com.unicorn.edumng.enrollsvc.biz.domain.StudentProfile;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 수강생 프로필 JPA 엔티티
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Entity
@Table(name = "student_profile", schema = "enroll_svc")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentProfileEntity extends BaseTimeEntity {

    @Id
    @Column(name = "student_id", length = 40)
    private String studentId;

    @Column(name = "name", length = 80, nullable = false)
    private String name;

    @Column(name = "email", length = 255, unique = true)
    private String email;

    @Column(name = "phone", length = 30)
    private String phone;

    @Column(name = "total_enrollments", nullable = false)
    private int totalEnrollments;

    @Column(name = "completed_courses", nullable = false)
    private int completedCourses;

    @Convert(converter = JsonStringListConverter.class)
    @Column(name = "segments", columnDefinition = "jsonb", nullable = false)
    private List<String> segments;

    @Column(name = "last_enrolled_at")
    private OffsetDateTime lastEnrolledAt;

    /**
     * 도메인 모델로 변환
     */
    public StudentProfile toDomain() {
        return StudentProfile.builder()
                .studentId(studentId)
                .name(name)
                .email(email)
                .phone(phone)
                .totalEnrollments(totalEnrollments)
                .completedCourses(completedCourses)
                .segments(segments)
                .lastEnrolledAt(lastEnrolledAt)
                .build();
    }

    /**
     * 도메인 모델로부터 엔티티 생성
     */
    public static StudentProfileEntity fromDomain(StudentProfile domain) {
        return StudentProfileEntity.builder()
                .studentId(domain.getStudentId())
                .name(domain.getName())
                .email(domain.getEmail())
                .phone(domain.getPhone())
                .totalEnrollments(domain.getTotalEnrollments())
                .completedCourses(domain.getCompletedCourses())
                .segments(domain.getSegments())
                .lastEnrolledAt(domain.getLastEnrolledAt())
                .build();
    }
}
