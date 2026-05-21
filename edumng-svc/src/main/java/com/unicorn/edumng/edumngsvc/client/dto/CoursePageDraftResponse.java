package com.unicorn.edumng.edumngsvc.client.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 강좌 소개페이지 초안 생성 응답 DTO
 *
 * <p>ai-svc CoursePageDraftResponse 스키마와 일치한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CoursePageDraftResponse {

    /** 요청 식별자 */
    private String requestId;

    /** 생성 상태 (QUEUED, COMPLETED, FALLBACK) */
    private String status;

    /** 초안 목록 (최대 3안) */
    private List<CoursePageDraft> drafts;

    /**
     * 소개페이지 초안
     */
    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CoursePageDraft {

        /** 초안 번호 (1~3) */
        private int draftNo;

        /** 헤드라인 */
        private String headline;

        /** 본문 */
        private String body;

        /** 타겟 수강생 설명 */
        private String targetAudience;
    }
}
