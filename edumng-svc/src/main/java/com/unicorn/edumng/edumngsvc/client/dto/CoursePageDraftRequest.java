package com.unicorn.edumng.edumngsvc.client.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 강좌 소개페이지 초안 생성 요청 DTO
 *
 * <p>ai-svc CoursePageDraftRequest 스키마와 일치한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CoursePageDraftRequest {

    /** 요청 식별자 */
    private String requestId;

    /** 강사 ID */
    private String instructorId;

    /** 강좌 컨텍스트 */
    private CourseContext course;

    /** 커리큘럼 회차 목록 */
    private List<CurriculumSession> curriculum;

    /** 강사 프로필 컨텍스트 */
    private InstructorProfile instructorProfile;

    /**
     * 강좌 컨텍스트
     */
    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CourseContext {
        private String title;
        private int price;
        private int capacity;
        private String scheduleSummary;
    }

    /**
     * 커리큘럼 회차
     */
    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CurriculumSession {
        private int sessionNo;
        private String topic;
        private String learningGoal;
    }

    /**
     * 강사 프로필 컨텍스트
     */
    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InstructorProfile {
        private String displayName;
        private String careerSummary;
        private List<String> proofPoints;
    }
}
