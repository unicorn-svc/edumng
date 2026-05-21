package com.unicorn.edumng.edumngsvc.domain;

import lombok.Builder;
import lombok.Getter;

/**
 * 알림 요청 도메인 모델
 *
 * <p>다채널 알림 발송 요청 정보를 표현한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class NotificationRequestDomain {

    private String requestId;
    private String instructorId;
    private String templateKey;

    /** 발송 채널 목록 (JSON) */
    private String channels;

    /** 수신자 목록 (JSON) */
    private String recipients;

    /** 야간 차단 여부 */
    private boolean nightBlock;

    /** 상태: QUEUED / SENT / FAILED / BLOCKED */
    private String status;
}
