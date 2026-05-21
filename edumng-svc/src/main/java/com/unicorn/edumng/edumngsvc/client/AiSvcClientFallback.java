package com.unicorn.edumng.edumngsvc.client;

import com.unicorn.edumng.edumngsvc.client.dto.CoursePageDraftRequest;
import com.unicorn.edumng.edumngsvc.client.dto.CoursePageDraftResponse;
import com.unicorn.edumng.edumngsvc.client.dto.CurriculumParseRequest;
import com.unicorn.edumng.edumngsvc.client.dto.CurriculumParseResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * AI 서비스 클라이언트 폴백 구현체
 *
 * <p>CircuitBreaker OPEN 또는 예외 발생 시 안전한 기본 응답을 반환한다.</p>
 * <p>폴백 전략 (ai-service-design.md §4 기준):
 * <ul>
 *   <li>소개페이지: 기본 템플릿 3안 반환 (FALLBACK 상태)</li>
 *   <li>커리큘럼: NEEDS_MANUAL_INPUT 상태 반환</li>
 * </ul>
 * </p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Component
public class AiSvcClientFallback implements AiSvcClient {

    /**
     * 소개페이지 생성 폴백: 기본 템플릿 3안을 반환한다.
     *
     * <p>AI 서비스 장애 시 강사가 직접 수정할 수 있는 기본 문구를 제공한다.</p>
     *
     * @param request 소개페이지 생성 요청
     * @return FALLBACK 상태의 기본 템플릿 3안
     */
    @Override
    public CoursePageDraftResponse generateCoursePages(CoursePageDraftRequest request) {
        log.warn("[AiSvcClientFallback] 소개페이지 생성 폴백 반환: requestId={}",
                request != null ? request.getRequestId() : "null");

        String title = request != null && request.getCourse() != null
                ? request.getCourse().getTitle()
                : "강좌";

        return CoursePageDraftResponse.builder()
                .requestId(request != null ? request.getRequestId() : "fallback")
                .status("FALLBACK")
                .drafts(List.of(
                        CoursePageDraftResponse.CoursePageDraft.builder()
                                .draftNo(1)
                                .headline("[초안 1] " + title + " — 실무 중심 학습")
                                .body("이 강좌에서는 " + title + "의 핵심 내용을 실습 위주로 학습합니다.")
                                .targetAudience("실무 역량을 키우고 싶은 분")
                                .build(),
                        CoursePageDraftResponse.CoursePageDraft.builder()
                                .draftNo(2)
                                .headline("[초안 2] " + title + " — 기초부터 실전까지")
                                .body("체계적인 커리큘럼으로 " + title + "을 빠르게 습득하세요.")
                                .targetAudience("기초부터 탄탄하게 시작하고 싶은 분")
                                .build(),
                        CoursePageDraftResponse.CoursePageDraft.builder()
                                .draftNo(3)
                                .headline("[초안 3] " + title + " — 현장 전문가가 알려주는")
                                .body("현장 경험을 바탕으로 " + title + "의 실용적 노하우를 전달합니다.")
                                .targetAudience("현장 노하우를 빠르게 습득하고 싶은 분")
                                .build()
                ))
                .build();
    }

    /**
     * 커리큘럼 파싱 폴백: NEEDS_MANUAL_INPUT 상태를 반환한다.
     *
     * <p>AI 파싱 실패 시 수기 입력을 안내하는 응답을 제공한다.</p>
     *
     * @param request 커리큘럼 파싱 요청
     * @return NEEDS_MANUAL_INPUT 상태 응답
     */
    @Override
    public CurriculumParseResponse parseCurriculum(CurriculumParseRequest request) {
        log.warn("[AiSvcClientFallback] 커리큘럼 파싱 폴백 반환: fileId={}",
                request != null ? request.getFileId() : "null");

        return CurriculumParseResponse.builder()
                .fileId(request != null ? request.getFileId() : "fallback")
                .parseStatus("NEEDS_MANUAL_INPUT")
                .sessions(List.of())
                .warnings(List.of("AI 서비스를 일시적으로 사용할 수 없습니다. 커리큘럼을 수동으로 입력해 주세요."))
                .build();
    }
}
