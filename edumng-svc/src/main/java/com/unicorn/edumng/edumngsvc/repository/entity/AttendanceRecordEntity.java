package com.unicorn.edumng.edumngsvc.repository.entity;

import com.unicorn.edumng.common.entity.BaseTimeEntity;
import com.unicorn.edumng.edumngsvc.domain.AttendanceRecord;
import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

/**
 * 출결 기록 JPA 엔티티
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Entity
@Table(name = "attendance_record", schema = "edumng_svc")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceRecordEntity extends BaseTimeEntity {

    @Id
    @Column(name = "attendance_id", length = 40)
    private String attendanceId;

    @Column(name = "course_id", length = 40, nullable = false)
    private String courseId;

    @Column(name = "session_id", length = 40, nullable = false)
    private String sessionId;

    @Column(name = "student_id", length = 40, nullable = false)
    private String studentId;

    @Column(name = "joined_at", nullable = false)
    private OffsetDateTime joinedAt;

    @Column(name = "left_at")
    private OffsetDateTime leftAt;

    @Column(name = "minutes", nullable = false)
    private int minutes;

    /**
     * 도메인 객체로 변환
     */
    public AttendanceRecord toDomain() {
        return AttendanceRecord.builder()
                .attendanceId(attendanceId)
                .courseId(courseId)
                .sessionId(sessionId)
                .studentId(studentId)
                .joinedAt(joinedAt)
                .leftAt(leftAt)
                .minutes(minutes)
                .build();
    }

    /**
     * 도메인 객체에서 엔티티 생성
     */
    public static AttendanceRecordEntity fromDomain(AttendanceRecord domain) {
        return AttendanceRecordEntity.builder()
                .attendanceId(domain.getAttendanceId())
                .courseId(domain.getCourseId())
                .sessionId(domain.getSessionId())
                .studentId(domain.getStudentId())
                .joinedAt(domain.getJoinedAt())
                .leftAt(domain.getLeftAt())
                .minutes(domain.getMinutes())
                .build();
    }
}
