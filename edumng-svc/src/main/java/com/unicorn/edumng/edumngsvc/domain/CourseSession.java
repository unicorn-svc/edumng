package com.unicorn.edumng.edumngsvc.domain;

import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;

/**
 * 강좌 회차 도메인 모델
 *
 * <p>강좌의 각 회차(라이브 세션) 정보를 표현한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class CourseSession {

    private String sessionId;
    private String courseId;
    private int sessionNo;
    private OffsetDateTime startsAt;
    private OffsetDateTime endsAt;
    private String topic;
}
