package com.unicorn.edumng.enrollsvc.biz.domain;

import lombok.Builder;
import lombok.Getter;

/**
 * 좌석 점유 정책 도메인 모델
 *
 * <p>수강신청 시 좌석 점유 규칙과 정원 한도를 관리한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class SeatLockPolicy {

    /** 강좌 정원 */
    private int capacity;

    /** 현재 예약 수 (RESERVED + CONFIRMED) */
    private int reservedCount;

    /** 좌석 점유 유효 시간 (초) */
    private long lockDurationSeconds;

    /**
     * 좌석 사용 가능 여부 확인
     *
     * @return true if seat available
     */
    public boolean hasSeat() {
        return reservedCount < capacity;
    }

    /**
     * 대기열 등록 필요 여부 확인
     *
     * @return true if waitlist required
     */
    public boolean requiresWaitlist() {
        return reservedCount >= capacity;
    }

    /**
     * 잔여 좌석 수
     *
     * @return remaining seats (최소 0)
     */
    public int remainingSeats() {
        return Math.max(0, capacity - reservedCount);
    }
}
