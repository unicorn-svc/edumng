package com.unicorn.edumng.edumngsvc.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 콕핏 요약 응답 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class CockpitSummaryResponse {

    private String instructorId;
    private String courseId;
    private List<CockpitCardDto> cards;
    private boolean stale;
    private OffsetDateTime lastSuccessfulAt;

    /** 콕핏 카드 DTO */
    @Getter
    @Builder
    public static class CockpitCardDto {
        private String type;
        private String title;
        private int count;
        private String severity;
        private OffsetDateTime updatedAt;
    }
}
