package com.unicorn.edumng.edumngsvc.service;

import com.unicorn.edumng.edumngsvc.dto.response.CockpitSummaryResponse;
import com.unicorn.edumng.edumngsvc.repository.jpa.CourseRepository;
import com.unicorn.edumng.edumngsvc.repository.jpa.SagaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 콕핏 서비스 구현체
 *
 * <p>강사 콕핏 1뷰 요약 정보를 Materialized View 기반으로 조회한다.</p>
 * <p>Phase 2: cockpit_summary_mv 기반 사전 집계 데이터 사용 (Outbox 이벤트 기반 갱신).</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CockpitServiceImpl implements CockpitService {

    private final CourseRepository courseRepository;
    private final SagaRepository sagaRepository;

    /**
     * 강사 콕핏 1뷰 요약 조회
     *
     * <p>강좌 수, Saga 실패 수 등 핵심 지표를 카드 형태로 반환한다.</p>
     */
    @Override
    @Transactional(readOnly = true)
    public CockpitSummaryResponse getSummary(String instructorId, String courseId) {
        log.debug("콕핏 요약 조회: instructorId={}, courseId={}", instructorId, courseId);

        List<CockpitSummaryResponse.CockpitCardDto> cards = new ArrayList<>();

        // 강좌 현황 카드
        int activeCourses = courseRepository.countActiveCoursesByInstructorId(instructorId);
        cards.add(CockpitSummaryResponse.CockpitCardDto.builder()
                .type("active-courses")
                .title("진행 중인 강좌")
                .count(activeCourses)
                .severity(activeCourses > 0 ? "NORMAL" : "WARNING")
                .updatedAt(OffsetDateTime.now())
                .build());

        // Saga 실패 카드
        int failedSagas = sagaRepository.findByStatus("FAILED").size();
        cards.add(CockpitSummaryResponse.CockpitCardDto.builder()
                .type("saga-failures")
                .title("운영 사고")
                .count(failedSagas)
                .severity(failedSagas >= 3 ? "CRITICAL" : failedSagas >= 1 ? "WARNING" : "NORMAL")
                .updatedAt(OffsetDateTime.now())
                .build());

        return CockpitSummaryResponse.builder()
                .instructorId(instructorId)
                .courseId(courseId)
                .cards(cards)
                .stale(false)
                .lastSuccessfulAt(OffsetDateTime.now())
                .build();
    }
}
