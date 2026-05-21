package com.unicorn.edumng.edumngsvc.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * 강사 콕핏 액션 큐 응답 DTO
 *
 * <p>오늘 처리할 액션 카드 목록을 반환.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class CockpitActionResponse {

    /** 액션 총 개수 (헤더 표시용) */
    private int totalCount;

    /** 액션 카드 목록 */
    private List<CockpitActionItem> items;

    @Getter
    @Builder
    public static class CockpitActionItem {
        /** 액션 타입 (PAYMENT_PENDING / LIVE_DDAY / REVIEW_RESPONSE / OPERATION_INCIDENT) */
        private String type;
        /** 카드 제목 (예: "🔴 입금 확정 대기 4건") */
        private String title;
        /** 카드 부가 정보 (예: "AI 자동화 기초 5기") */
        private String meta;
        /** 심각도 (error/warning/info/success) */
        private String severity;
        /** 액션 CTA 텍스트 (없으면 null) */
        private String ctaLabel;
        /** CTA URL (없으면 null) */
        private String ctaHref;
        /** 카운트 값 (제목 동적 구성용) */
        private int count;
        /** 관련 강좌 ID (있으면) */
        private String courseId;
    }
}
