package com.unicorn.edumng.enrollsvc.infra.gateway.impl;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * edumng-svc 강좌 정보 조회 Gateway
 *
 * <p>강좌 정원·가격 등 enroll-svc가 소유하지 않은 도메인 데이터를 edumng-svc에서 조회한다.</p>
 * <p>CircuitBreaker(edumng-svc) 적용 — 장애 시 안전한 기본값으로 폴백한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EdumngSvcClient {

    private final EdumngCourseFeignClient feignClient;

    @CircuitBreaker(name = "edumng-svc", fallbackMethod = "getCourseFallback")
    public CourseDetailDto getCourse(String courseId) {
        log.debug("[EdumngSvcClient] 강좌 조회: courseId={}", courseId);
        return feignClient.getCourse(courseId);
    }

    public CourseDetailDto getCourseFallback(String courseId, Throwable t) {
        log.warn("[EdumngSvcClient] 강좌 조회 실패, 폴백 반환. courseId={}, cause={}", courseId, t.getMessage());
        return new CourseDetailDto(courseId, null, "", 0, 0, null, null, null, null);
    }

    @FeignClient(name = "edumng-course-svc", url = "${app.edumng-svc.url}")
    interface EdumngCourseFeignClient {

        @GetMapping("/api/v1/courses/{courseId}")
        CourseDetailDto getCourse(@PathVariable("courseId") String courseId);
    }

    public record CourseDetailDto(
            String courseId,
            String instructorId,
            String title,
            int capacity,
            int price,
            String publicUrl,
            String status,
            String completionPolicy,
            String aiCopyRequestId
    ) {}
}
