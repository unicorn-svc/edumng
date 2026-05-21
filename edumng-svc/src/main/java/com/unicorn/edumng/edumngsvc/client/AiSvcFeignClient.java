package com.unicorn.edumng.edumngsvc.client;

import com.unicorn.edumng.edumngsvc.client.dto.CoursePageDraftRequest;
import com.unicorn.edumng.edumngsvc.client.dto.CoursePageDraftResponse;
import com.unicorn.edumng.edumngsvc.client.dto.CurriculumParseRequest;
import com.unicorn.edumng.edumngsvc.client.dto.CurriculumParseResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * AI 서비스 FeignClient + CircuitBreaker 구현체
 *
 * <p>ai-svc의 소개페이지 초안 생성·커리큘럼 파싱 엔드포인트를 호출한다.</p>
 * <p>CircuitBreaker(ai-svc) 적용: 장애 시 {@link AiSvcClientFallback}이 호출된다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Primary
@Component
@Slf4j
public class AiSvcFeignClient implements AiSvcClient {

    private final AiContentFeignClient aiContentFeignClient;
    private final AiParserFeignClient aiParserFeignClient;
    private final AiSvcClientFallback fallback;

    /**
     * AiSvcFeignClient 생성자
     *
     * @param aiContentFeignClient 소개페이지 Feign 클라이언트
     * @param aiParserFeignClient  커리큘럼 파싱 Feign 클라이언트
     * @param fallback             폴백 구현체
     */
    public AiSvcFeignClient(AiContentFeignClient aiContentFeignClient,
                             AiParserFeignClient aiParserFeignClient,
                             AiSvcClientFallback fallback) {
        this.aiContentFeignClient = aiContentFeignClient;
        this.aiParserFeignClient = aiParserFeignClient;
        this.fallback = fallback;
    }

    /**
     * 강좌 소개페이지 초안 3안을 생성한다.
     *
     * <p>CircuitBreaker ai-svc 적용. 장애 시 기본 템플릿 3안을 반환한다.</p>
     *
     * @param request 소개페이지 생성 요청
     * @return 소개페이지 초안 응답
     */
    @Override
    @CircuitBreaker(name = "ai-svc", fallbackMethod = "generateCoursePagesFallback")
    public CoursePageDraftResponse generateCoursePages(CoursePageDraftRequest request) {
        log.debug("[AiSvcFeignClient] 소개페이지 생성 요청: requestId={}", request.getRequestId());
        CoursePageDraftResponse response = aiContentFeignClient.generateCoursePages(request);
        log.debug("[AiSvcFeignClient] 소개페이지 생성 응답: status={}", response.getStatus());
        return response;
    }

    /**
     * 소개페이지 생성 CircuitBreaker 폴백
     *
     * @param request 요청 DTO
     * @param t       발생한 예외
     * @return 기본 템플릿 응답
     */
    public CoursePageDraftResponse generateCoursePagesFallback(CoursePageDraftRequest request, Throwable t) {
        log.warn("[AiSvcFeignClient] 소개페이지 생성 실패, 폴백 반환. cause={}", t.getMessage());
        return fallback.generateCoursePages(request);
    }

    /**
     * 커리큘럼 엑셀을 구조화 JSON으로 파싱한다.
     *
     * <p>CircuitBreaker ai-svc 적용. 장애 시 NEEDS_MANUAL_INPUT 응답을 반환한다.</p>
     *
     * @param request 커리큘럼 파싱 요청
     * @return 파싱 결과 응답
     */
    @Override
    @CircuitBreaker(name = "ai-svc", fallbackMethod = "parseCurriculumFallback")
    public CurriculumParseResponse parseCurriculum(CurriculumParseRequest request) {
        log.debug("[AiSvcFeignClient] 커리큘럼 파싱 요청: fileId={}", request.getFileId());
        CurriculumParseResponse response = aiParserFeignClient.parseCurriculum(request);
        log.debug("[AiSvcFeignClient] 커리큘럼 파싱 응답: status={}", response.getParseStatus());
        return response;
    }

    /**
     * 커리큘럼 파싱 CircuitBreaker 폴백
     *
     * @param request 요청 DTO
     * @param t       발생한 예외
     * @return NEEDS_MANUAL_INPUT 응답
     */
    public CurriculumParseResponse parseCurriculumFallback(CurriculumParseRequest request, Throwable t) {
        log.warn("[AiSvcFeignClient] 커리큘럼 파싱 실패, 폴백 반환. cause={}", t.getMessage());
        return fallback.parseCurriculum(request);
    }

    // ── Inner: Feign Client 정의 ─────────────────────────────────────────────

    /**
     * ai-svc /api/v1/internal/content/course-pages Feign 클라이언트
     */
    @FeignClient(name = "ai-content-svc", url = "${app.ai-svc.url}")
    interface AiContentFeignClient {

        /**
         * 강좌 소개페이지 초안 생성
         *
         * @param request 소개페이지 생성 요청
         * @return 초안 응답 (3안)
         */
        @PostMapping("/api/v1/internal/content/course-pages")
        CoursePageDraftResponse generateCoursePages(@RequestBody CoursePageDraftRequest request);
    }

    /**
     * ai-svc /api/v1/internal/parse/curriculum Feign 클라이언트
     */
    @FeignClient(name = "ai-parser-svc", url = "${app.ai-svc.url}")
    interface AiParserFeignClient {

        /**
         * 커리큘럼 엑셀 파싱
         *
         * @param request 파싱 요청
         * @return 파싱 결과
         */
        @PostMapping("/api/v1/internal/parse/curriculum")
        CurriculumParseResponse parseCurriculum(@RequestBody CurriculumParseRequest request);
    }
}
