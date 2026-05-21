package com.unicorn.edumng.edumngsvc.domain;

import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;

/**
 * 콕핏 카드 도메인 모델
 *
 * <p>강사 콕핏 1뷰의 단위 카드 정보를 표현한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class CockpitCard {

    private String type;
    private String title;
    private int count;

    /** 심각도: NORMAL / WARNING / CRITICAL */
    private String severity;

    private OffsetDateTime updatedAt;

    /**
     * 심각도를 count 기준으로 자동 판정
     *
     * @param warnThreshold    WARNING 기준값
     * @param criticalThreshold CRITICAL 기준값
     * @return 적용된 CockpitCard
     */
    public CockpitCard withAutoSeverity(int warnThreshold, int criticalThreshold) {
        String s = count >= criticalThreshold ? "CRITICAL"
                : count >= warnThreshold ? "WARNING"
                : "NORMAL";
        return CockpitCard.builder()
                .type(this.type)
                .title(this.title)
                .count(this.count)
                .severity(s)
                .updatedAt(this.updatedAt != null ? this.updatedAt : OffsetDateTime.now())
                .build();
    }
}
