package com.unicorn.edumng.enrollsvc.infra.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Builder;
import lombok.Getter;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 강좌별 채널 유입 통계
 *
 * <p>현재 EnrollmentEntity에 referralChannel 컬럼이 영속화되어 있지 않아 빈 배열을 반환한다.
 * 추후 enrollment 컬럼 추가 + 그룹 집계 쿼리로 확장한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Tag(name = "Channel Stats", description = "채널별 유입 통계")
@RestController
@RequestMapping("/api/v1/courses")
public class ChannelStatsController {

    @Operation(summary = "강좌별 채널 유입 통계", description = "신청 채널별 신청·입금 집계.")
    @GetMapping("/{courseId}/channels/stats")
    public ResponseEntity<ChannelStatsResponse> getChannelStats(@PathVariable String courseId) {
        return ResponseEntity.ok(ChannelStatsResponse.builder()
                .courseId(courseId)
                .items(List.of())
                .build());
    }

    @Getter
    @Builder
    public static class ChannelStatsResponse {
        private String courseId;
        private List<ChannelStatItem> items;
    }

    @Getter
    @Builder
    public static class ChannelStatItem {
        private String channel;
        private int applied;
        private int paid;
    }
}
