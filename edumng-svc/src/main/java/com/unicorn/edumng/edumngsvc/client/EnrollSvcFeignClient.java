package com.unicorn.edumng.edumngsvc.client;

import com.unicorn.edumng.edumngsvc.client.dto.EnrollmentSummaryResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * enroll-svc FeignClient + CircuitBreaker 구현체
 *
 * <p>enroll-svc의 수강신청 집계 엔드포인트를 호출한다.</p>
 * <p>CircuitBreaker(enroll-svc) 적용: 장애 시 enrolledCount·pendingCount 0으로 폴백한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Primary
@Component
@Slf4j
public class EnrollSvcFeignClient implements EnrollSvcClient {

    private final EnrollSummaryFeignClient feignClient;

    public EnrollSvcFeignClient(EnrollSummaryFeignClient feignClient) {
        this.feignClient = feignClient;
    }

    @Override
    @CircuitBreaker(name = "enroll-svc", fallbackMethod = "getEnrollmentSummaryFallback")
    public EnrollmentSummaryResponse getEnrollmentSummary(String courseId) {
        log.debug("[EnrollSvcFeignClient] 수강신청 집계 요청: courseId={}", courseId);
        return feignClient.getEnrollmentSummary(courseId);
    }

    public EnrollmentSummaryResponse getEnrollmentSummaryFallback(String courseId, Throwable t) {
        log.warn("[EnrollSvcFeignClient] 수강신청 집계 실패, 폴백 반환. courseId={}, cause={}", courseId, t.getMessage());
        return EnrollmentSummaryResponse.builder()
                .courseId(courseId)
                .reservedCount(0)
                .confirmedCount(0)
                .waitlistCount(0)
                .unmatchedPaymentCount(0)
                .conflictPaymentCount(0)
                .build();
    }

    @FeignClient(name = "enroll-summary-svc", url = "${app.enroll-svc.url}")
    interface EnrollSummaryFeignClient {

        @GetMapping("/api/v1/courses/{courseId}/enrollment-summary")
        EnrollmentSummaryResponse getEnrollmentSummary(@PathVariable("courseId") String courseId);
    }
}
