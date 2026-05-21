package com.unicorn.edumng.edumngsvc.domain;

import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;

/**
 * 구독 도메인 모델
 *
 * <p>강사의 서비스 구독 플랜 및 상태를 표현한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class Subscription {

    private String subscriptionId;
    private String instructorId;

    /** 구독 플랜: FREE / BASIC / PRO */
    private String plan;

    /** 구독 상태: ACTIVE / GRACE / EXPIRED / CANCELED */
    private String status;

    private OffsetDateTime nextBillingAt;
    private String usageSnapshot;

    /**
     * 강좌 생성 가능 여부 확인
     *
     * @param currentCourseCount 현재 강좌 수
     * @return 생성 가능하면 true
     */
    public boolean canCreateCourse(int currentCourseCount) {
        if ("EXPIRED".equals(status) || "CANCELED".equals(status)) {
            return false;
        }
        return switch (plan) {
            case "FREE" -> currentCourseCount < 1;
            case "BASIC" -> currentCourseCount < 5;
            case "PRO" -> true;
            default -> false;
        };
    }

    /**
     * 구독이 활성 상태인지 확인
     */
    public boolean isActive() {
        return "ACTIVE".equals(status) || "GRACE".equals(status);
    }
}
