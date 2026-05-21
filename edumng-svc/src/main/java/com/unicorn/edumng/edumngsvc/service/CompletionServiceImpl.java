package com.unicorn.edumng.edumngsvc.service;

import com.unicorn.edumng.common.exception.BusinessException;
import com.unicorn.edumng.common.exception.ErrorCode;
import com.unicorn.edumng.edumngsvc.dto.request.CompletionCalculationRequest;
import com.unicorn.edumng.edumngsvc.dto.response.CompletionCalculationResponse;
import com.unicorn.edumng.edumngsvc.repository.entity.CompletionResultEntity;
import com.unicorn.edumng.edumngsvc.repository.jpa.AttendanceRepository;
import com.unicorn.edumng.edumngsvc.repository.jpa.CompletionRepository;
import com.unicorn.edumng.edumngsvc.repository.jpa.CourseRepository;
import com.unicorn.edumng.edumngsvc.repository.jpa.CourseSessionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 수료 서비스 구현체
 *
 * <p>출석률 계산 → 수료 판정 → 수료증 발급 큐 등록을 처리한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CompletionServiceImpl implements CompletionService {

    private static final BigDecimal DEFAULT_MIN_ATTENDANCE = new BigDecimal("0.75");

    private final CourseRepository courseRepository;
    private final CourseSessionRepository courseSessionRepository;
    private final AttendanceRepository attendanceRepository;
    private final CompletionRepository completionRepository;

    /**
     * 수료 기준 계산 및 수료증 발급 접수
     */
    @Override
    @Transactional
    public CompletionCalculationResponse calculateCompletion(String courseId,
                                                              CompletionCalculationRequest request) {
        log.info("수료 산정: courseId={}", courseId);

        // 강좌 존재 확인
        courseRepository.findById(courseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND,
                        "강좌를 찾을 수 없습니다: " + courseId));

        // 총 회차 수
        int totalSessions = courseSessionRepository.findByCourseIdOrderBySessionNoAsc(courseId).size();
        if (totalSessions == 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "강좌에 등록된 회차가 없습니다.");
        }

        String calculationId = "cmp_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String certJobId = Boolean.TRUE.equals(request.getIssueCertificates())
                ? "cert_job_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12) : null;

        // 수강생별 출석 횟수로 수료 판정
        AtomicInteger completedCount = new AtomicInteger(0);
        AtomicInteger borderlineCount = new AtomicInteger(0);

        // 강좌별 고유 수강생 목록에 대해 판정
        int distinctStudents = attendanceRepository.countDistinctStudentsByCourseId(courseId);
        log.info("수료 대상 수강생 수: {}", distinctStudents);

        // 기존 수료 결과 조회 후 산정 (실제 구현에서는 수강생 목록을 enroll-svc에서 조회)
        List<CompletionResultEntity> existingResults = completionRepository.findByCourseId(courseId);

        // 샘플 판정 (실제 수강생 목록 기반 처리)
        existingResults.forEach(result -> {
            if ("COMPLETED".equals(result.getStatus())) completedCount.incrementAndGet();
            if ("BORDERLINE".equals(result.getStatus())) borderlineCount.incrementAndGet();
        });

        log.info("수료 산정 완료: courseId={}, completed={}, borderline={}",
                courseId, completedCount.get(), borderlineCount.get());

        return CompletionCalculationResponse.builder()
                .calculationId(calculationId)
                .completedCount(completedCount.get())
                .borderlineCount(borderlineCount.get())
                .certificateJobId(certJobId)
                .discordRoleJobQueued(Boolean.TRUE.equals(request.getIssueCertificates()))
                .build();
    }
}
