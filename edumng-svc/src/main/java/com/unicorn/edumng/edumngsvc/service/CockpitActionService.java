package com.unicorn.edumng.edumngsvc.service;

import com.unicorn.edumng.edumngsvc.client.EnrollSvcClient;
import com.unicorn.edumng.edumngsvc.client.dto.EnrollmentSummaryResponse;
import com.unicorn.edumng.edumngsvc.dto.response.CockpitActionResponse;
import com.unicorn.edumng.edumngsvc.dto.response.CockpitActionResponse.CockpitActionItem;
import com.unicorn.edumng.edumngsvc.repository.entity.CourseEntity;
import com.unicorn.edumng.edumngsvc.repository.entity.CourseSessionEntity;
import com.unicorn.edumng.edumngsvc.repository.jpa.CourseRepository;
import com.unicorn.edumng.edumngsvc.repository.jpa.CourseSessionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 콕핏 액션 큐 서비스
 *
 * <p>강사가 오늘 처리할 액션 카드를 도메인 데이터로부터 동적으로 구성한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CockpitActionService {

    private final CourseRepository courseRepository;
    private final CourseSessionRepository courseSessionRepository;
    private final EnrollSvcClient enrollSvcClient;

    @Transactional(readOnly = true)
    public CockpitActionResponse getActions(String instructorId) {
        List<CockpitActionItem> items = new ArrayList<>();
        List<CourseEntity> courses = courseRepository.findByInstructorId(instructorId);

        // 1. 입금 확정 대기 — 모든 강좌의 RESERVED 합산
        int totalPending = 0;
        String pendingCourseId = null;
        String pendingCourseTitle = null;
        for (CourseEntity c : courses) {
            EnrollmentSummaryResponse s = enrollSvcClient.getEnrollmentSummary(c.getCourseId());
            int reserved = s.getReservedCount();
            if (reserved > 0) {
                totalPending += reserved;
                if (pendingCourseId == null) {
                    pendingCourseId = c.getCourseId();
                    pendingCourseTitle = c.getTitle();
                }
            }
        }
        if (totalPending > 0) {
            items.add(CockpitActionItem.builder()
                    .type("PAYMENT_PENDING")
                    .title("🔴 입금 확정 대기 " + totalPending + "건")
                    .meta(pendingCourseTitle != null ? pendingCourseTitle : "")
                    .severity("error")
                    .ctaLabel("한 번에 확정 →")
                    .ctaHref("/courses/" + pendingCourseId)
                    .count(totalPending)
                    .courseId(pendingCourseId)
                    .build());
        }

        // 2. 라이브 D-1 — 향후 48시간 내 시작 회차
        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime cutoff = now.plusHours(48);
        record UpcomingSession(CourseEntity course, CourseSessionEntity session) {}
        List<UpcomingSession> upcoming = new ArrayList<>();
        for (CourseEntity c : courses) {
            List<CourseSessionEntity> sessions = courseSessionRepository.findByCourseIdOrderBySessionNoAsc(c.getCourseId());
            for (CourseSessionEntity s : sessions) {
                if (s.getStartsAt() != null
                        && s.getStartsAt().isAfter(now)
                        && s.getStartsAt().isBefore(cutoff)) {
                    upcoming.add(new UpcomingSession(c, s));
                }
            }
        }
        upcoming.sort(Comparator.comparing(u -> u.session().getStartsAt()));
        if (!upcoming.isEmpty()) {
            UpcomingSession u = upcoming.get(0);
            long hoursUntil = Duration.between(now, u.session().getStartsAt()).toHours();
            String when = hoursUntil <= 24
                    ? "D-1"
                    : "D-2";
            items.add(CockpitActionItem.builder()
                    .type("LIVE_DDAY")
                    .title("🟡 라이브 시작 " + when)
                    .meta(u.course().getTitle() + " · " + u.session().getSessionNo() + "회차 ("
                            + u.session().getStartsAt().toLocalDateTime().toString() + ")")
                    .severity("warning")
                    .count(1)
                    .courseId(u.course().getCourseId())
                    .build());
        }

        // 3. 후기 응답 — Phase 3+ 미구현, 응답에서 제외

        return CockpitActionResponse.builder()
                .totalCount(items.size())
                .items(items)
                .build();
    }
}
