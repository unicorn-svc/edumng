package com.unicorn.edumng.edumngsvc.domain;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * 강좌 도메인 모델
 *
 * <p>강좌 기본 정보, 회차 목록, 수료 정책을 포함한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class Course {

    private String courseId;
    private String instructorId;
    private String title;
    private int capacity;
    private int price;
    private String publicUrl;
    private String status;
    private String completionPolicy;
    private String aiCopyRequestId;
    private List<CourseSession> sessions;

    /**
     * 강좌 공개(PUBLISHED) 상태 전환
     */
    public Course publish(String publicUrl) {
        return Course.builder()
                .courseId(this.courseId)
                .instructorId(this.instructorId)
                .title(this.title)
                .capacity(this.capacity)
                .price(this.price)
                .publicUrl(publicUrl)
                .status("PUBLISHED")
                .completionPolicy(this.completionPolicy)
                .aiCopyRequestId(this.aiCopyRequestId)
                .sessions(this.sessions)
                .build();
    }

    /**
     * 강좌 초안(DRAFT) 상태 확인
     */
    public boolean isDraft() {
        return "DRAFT".equals(status);
    }
}
