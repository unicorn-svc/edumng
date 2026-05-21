package com.unicorn.edumng.edumngsvc.repository.entity;

import com.unicorn.edumng.common.entity.BaseTimeEntity;
import com.unicorn.edumng.edumngsvc.domain.CourseSession;
import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

/**
 * 강좌 회차 JPA 엔티티
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Entity
@Table(name = "course_session", schema = "edumng_svc")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CourseSessionEntity extends BaseTimeEntity {

    @Id
    @Column(name = "session_id", length = 40)
    private String sessionId;

    @Column(name = "course_id", length = 40, nullable = false)
    private String courseId;

    @Column(name = "session_no", nullable = false)
    private int sessionNo;

    @Column(name = "starts_at", nullable = false)
    private OffsetDateTime startsAt;

    @Column(name = "ends_at", nullable = false)
    private OffsetDateTime endsAt;

    @Column(name = "topic", length = 200)
    private String topic;

    /**
     * 도메인 객체로 변환
     */
    public CourseSession toDomain() {
        return CourseSession.builder()
                .sessionId(sessionId)
                .courseId(courseId)
                .sessionNo(sessionNo)
                .startsAt(startsAt)
                .endsAt(endsAt)
                .topic(topic)
                .build();
    }

    /**
     * 도메인 객체에서 엔티티 생성
     */
    public static CourseSessionEntity fromDomain(CourseSession domain) {
        return CourseSessionEntity.builder()
                .sessionId(domain.getSessionId())
                .courseId(domain.getCourseId())
                .sessionNo(domain.getSessionNo())
                .startsAt(domain.getStartsAt())
                .endsAt(domain.getEndsAt())
                .topic(domain.getTopic())
                .build();
    }
}
