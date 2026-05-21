package com.unicorn.edumng.enrollsvc.biz.domain;

import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 수강생 마스터 프로필 도메인 모델
 *
 * <p>수강생의 누적 이력과 CRM 세그먼트를 관리한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class StudentProfile {

    /** 수강생 ID */
    private String studentId;

    /** 이름 */
    private String name;

    /** 이메일 */
    private String email;

    /** 휴대폰 번호 */
    private String phone;

    /** 누적 신청 수 */
    private int totalEnrollments;

    /** 수료 강좌 수 */
    private int completedCourses;

    /** 세그먼트 목록 */
    private List<String> segments;

    /** 마지막 신청 시각 */
    private OffsetDateTime lastEnrolledAt;

    /**
     * 신청 완료 시 프로필 업데이트
     *
     * @return 업데이트된 StudentProfile
     */
    public StudentProfile onEnrollment() {
        return StudentProfile.builder()
                .studentId(this.studentId)
                .name(this.name)
                .email(this.email)
                .phone(this.phone)
                .totalEnrollments(this.totalEnrollments + 1)
                .completedCourses(this.completedCourses)
                .segments(this.segments)
                .lastEnrolledAt(OffsetDateTime.now())
                .build();
    }

    /**
     * 수료 완료 시 프로필 업데이트
     *
     * @return 업데이트된 StudentProfile
     */
    public StudentProfile onCompletion() {
        return StudentProfile.builder()
                .studentId(this.studentId)
                .name(this.name)
                .email(this.email)
                .phone(this.phone)
                .totalEnrollments(this.totalEnrollments)
                .completedCourses(this.completedCourses + 1)
                .segments(this.segments)
                .lastEnrolledAt(this.lastEnrolledAt)
                .build();
    }
}
