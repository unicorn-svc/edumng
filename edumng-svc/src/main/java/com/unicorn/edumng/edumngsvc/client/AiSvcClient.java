package com.unicorn.edumng.edumngsvc.client;

import com.unicorn.edumng.edumngsvc.client.dto.CoursePageDraftRequest;
import com.unicorn.edumng.edumngsvc.client.dto.CoursePageDraftResponse;
import com.unicorn.edumng.edumngsvc.client.dto.CurriculumParseRequest;
import com.unicorn.edumng.edumngsvc.client.dto.CurriculumParseResponse;

/**
 * AI 서비스 클라이언트 인터페이스
 *
 * <p>ai-svc의 강좌 소개페이지·커리큘럼 파싱 엔드포인트 호출 계약을 정의한다.</p>
 * <p>장애 시 캐시 또는 기본 템플릿 폴백을 반환한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 * @see docs/design/ai-service-design.md
 */
public interface AiSvcClient {

    /**
     * 강좌 소개페이지 초안 3안을 생성한다.
     *
     * <p>ai-svc POST /api/v1/internal/content/course-pages 호출.
     * 타임아웃(3s) 또는 장애 시 기본 템플릿 3안을 반환한다.</p>
     *
     * @param request 소개페이지 생성 요청 (강좌·커리큘럼·강사 프로필 포함)
     * @return 소개페이지 초안 응답 (3개 draft)
     */
    CoursePageDraftResponse generateCoursePages(CoursePageDraftRequest request);

    /**
     * 커리큘럼 엑셀을 구조화 JSON으로 파싱한다.
     *
     * <p>ai-svc POST /api/v1/internal/parse/curriculum 호출.
     * 타임아웃(2s) 또는 장애 시 NEEDS_MANUAL_INPUT 응답을 반환한다.</p>
     *
     * @param request 커리큘럼 파싱 요청 (fileId, instructorId 포함)
     * @return 파싱 결과 응답 (sessions 목록)
     */
    CurriculumParseResponse parseCurriculum(CurriculumParseRequest request);
}
