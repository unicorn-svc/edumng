package com.unicorn.edumng.edumngsvc.repository.entity;

import com.unicorn.edumng.common.entity.BaseTimeEntity;
import com.unicorn.edumng.edumngsvc.domain.Course;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.*;

/**
 * 강좌 JPA 엔티티
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Entity
@Table(name = "course", schema = "edumng_svc")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CourseEntity extends BaseTimeEntity {

    @Id
    @Column(name = "course_id", length = 40)
    private String courseId;

    @Column(name = "instructor_id", length = 40, nullable = false)
    private String instructorId;

    @Column(name = "title", length = 200, nullable = false)
    private String title;

    @Column(name = "capacity", nullable = false)
    private int capacity;

    @Column(name = "price", nullable = false)
    private int price;

    @Column(name = "public_url", length = 500)
    private String publicUrl;

    @Column(name = "status", length = 20, nullable = false)
    private String status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "completion_policy", columnDefinition = "jsonb")
    private String completionPolicy;

    @Column(name = "ai_copy_request_id", length = 80)
    private String aiCopyRequestId;

    /**
     * 도메인 객체로 변환
     */
    public Course toDomain() {
        return Course.builder()
                .courseId(courseId)
                .instructorId(instructorId)
                .title(title)
                .capacity(capacity)
                .price(price)
                .publicUrl(publicUrl)
                .status(status)
                .completionPolicy(completionPolicy)
                .aiCopyRequestId(aiCopyRequestId)
                .build();
    }

    /**
     * 도메인 객체에서 엔티티 생성
     */
    public static CourseEntity fromDomain(Course domain) {
        return CourseEntity.builder()
                .courseId(domain.getCourseId())
                .instructorId(domain.getInstructorId())
                .title(domain.getTitle())
                .capacity(domain.getCapacity())
                .price(domain.getPrice())
                .publicUrl(domain.getPublicUrl())
                .status(domain.getStatus())
                .completionPolicy(domain.getCompletionPolicy())
                .aiCopyRequestId(domain.getAiCopyRequestId())
                .build();
    }
}
