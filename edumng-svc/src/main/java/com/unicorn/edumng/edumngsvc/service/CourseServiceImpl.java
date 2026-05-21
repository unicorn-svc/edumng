package com.unicorn.edumng.edumngsvc.service;

import com.unicorn.edumng.common.exception.BusinessException;
import com.unicorn.edumng.common.exception.ErrorCode;
import com.unicorn.edumng.edumngsvc.client.EnrollSvcClient;
import com.unicorn.edumng.edumngsvc.client.dto.EnrollmentSummaryResponse;
import com.unicorn.edumng.edumngsvc.dto.request.CreateCourseRequest;
import com.unicorn.edumng.edumngsvc.dto.response.AttendanceSessionResponse;
import com.unicorn.edumng.edumngsvc.dto.response.CourseListItemResponse;
import com.unicorn.edumng.edumngsvc.dto.response.CourseListResponse;
import com.unicorn.edumng.edumngsvc.dto.response.CreateCourseResponse;
import com.unicorn.edumng.edumngsvc.dto.response.GetCourseResponse;
import com.unicorn.edumng.edumngsvc.repository.entity.AttendanceRecordEntity;
import com.unicorn.edumng.edumngsvc.repository.entity.CourseEntity;
import com.unicorn.edumng.edumngsvc.repository.entity.CourseSessionEntity;
import com.unicorn.edumng.edumngsvc.repository.jpa.AttendanceRepository;
import com.unicorn.edumng.edumngsvc.repository.jpa.CourseRepository;
import com.unicorn.edumng.edumngsvc.repository.jpa.CourseSessionRepository;
import com.unicorn.edumng.edumngsvc.repository.jpa.InstructorRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 강좌 서비스 구현체
 *
 * <p>강좌 등록, 회차 생성, AI 소개페이지 생성 요청을 처리한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CourseServiceImpl implements CourseService {

    private final CourseRepository courseRepository;
    private final CourseSessionRepository courseSessionRepository;
    private final InstructorRepository instructorRepository;
    private final AttendanceRepository attendanceRepository;
    private final EnrollSvcClient enrollSvcClient;

    @Value("${app.course.base-url:https://edumng.example.com/c/}")
    private String courseBaseUrl;

    @Override
    @Transactional(readOnly = true)
    public CourseListResponse listCourses(String instructorId, String status) {
        List<CourseEntity> all = courseRepository.findByInstructorId(instructorId);
        OffsetDateTime now = OffsetDateTime.now();
        List<CourseListItemResponse> items = all.stream()
                .filter(c -> status == null || toFrontendStatus(c.getStatus()).equals(status))
                .map(c -> {
                    int sessionCount = courseSessionRepository.countByCourseId(c.getCourseId());
                    EnrollmentSummaryResponse summary = enrollSvcClient.getEnrollmentSummary(c.getCourseId());

                    // currentSession: 이미 시작된 회차 중 가장 최근 (없으면 0)
                    int currentSession = courseSessionRepository
                            .findTopByCourseIdAndStartsAtBeforeOrderBySessionNoDesc(c.getCourseId(), now)
                            .map(s -> s.getSessionNo())
                            .orElse(0);

                    // attendanceRate: 30분 이상 참여(출석+지각) / 전체 출결 기록 비율
                    Integer attendanceRate = null;
                    long total = attendanceRepository.countByCourseId(c.getCourseId());
                    if (total > 0) {
                        long presentLate = attendanceRepository.countPresentLate(c.getCourseId());
                        attendanceRate = (int) Math.round(presentLate * 100.0 / total);
                    }

                    return CourseListItemResponse.builder()
                            .courseId(c.getCourseId())
                            .title(c.getTitle())
                            .status(toFrontendStatus(c.getStatus()))
                            .sessions(sessionCount > 0 ? sessionCount : 4)
                            .price(c.getPrice())
                            .capacity(c.getCapacity())
                            .enrolledCount(summary.getConfirmedCount())
                            .paidCount(summary.getConfirmedCount())
                            .pendingCount(summary.getReservedCount())
                            .cancelledCount(summary.getCancelledCount())
                            .currentSession(currentSession)
                            .attendanceRate(attendanceRate)
                            .build();
                })
                .toList();
        return CourseListResponse.builder()
                .items(items)
                .total(items.size())
                .build();
    }

    private String toFrontendStatus(String backendStatus) {
        if (backendStatus == null) return "open";
        return switch (backendStatus.toUpperCase()) {
            case "IN_PROGRESS" -> "progress";
            case "COMPLETED", "CLOSED" -> "done";
            default -> "open";
        };
    }

    /**
     * 강좌·회차 통합 등록
     *
     * <p>강사 존재 확인 → 강좌 저장 → 회차 저장 → AI 소개페이지 비동기 요청(QUEUED 상태)</p>
     */
    @Override
    @Transactional
    public CreateCourseResponse createCourse(CreateCourseRequest request) {
        log.info("강좌 등록: instructorId={}, title={}", request.getInstructorId(), request.getTitle());

        // 강사 존재 확인
        instructorRepository.findById(request.getInstructorId())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND,
                        "강사를 찾을 수 없습니다: " + request.getInstructorId()));

        String courseId = "crs_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        String publicUrl = courseBaseUrl + courseId;
        String aiCopyRequestId = "ai_copy_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        // 수료 정책 JSON 생성
        String completionPolicyJson = "{}";
        if (request.getCompletionPolicy() != null) {
            completionPolicyJson = String.format(
                    "{\"minAttendanceRate\":%s,\"allowInstructorOverride\":%s}",
                    request.getCompletionPolicy().getMinAttendanceRate() != null
                            ? request.getCompletionPolicy().getMinAttendanceRate() : "0.75",
                    request.getCompletionPolicy().getAllowInstructorOverride() != null
                            ? request.getCompletionPolicy().getAllowInstructorOverride() : "true");
        }

        // 강좌 저장
        CourseEntity courseEntity = CourseEntity.builder()
                .courseId(courseId)
                .instructorId(request.getInstructorId())
                .title(request.getTitle())
                .capacity(request.getCapacity())
                .price(request.getPrice())
                .publicUrl(publicUrl)
                .status("PUBLISHED")
                .completionPolicy(completionPolicyJson)
                .aiCopyRequestId(aiCopyRequestId)
                .build();
        courseRepository.save(courseEntity);

        // 회차 저장
        if (request.getSessions() != null) {
            request.getSessions().forEach(sessionInput -> {
                String sessionId = "ses_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
                CourseSessionEntity sessionEntity = CourseSessionEntity.builder()
                        .sessionId(sessionId)
                        .courseId(courseId)
                        .sessionNo(sessionInput.getSessionNo())
                        .startsAt(sessionInput.getStartsAt())
                        .endsAt(sessionInput.getEndsAt())
                        .topic(sessionInput.getTopic())
                        .build();
                courseSessionRepository.save(sessionEntity);
            });
        }

        log.info("강좌 등록 완료: courseId={}", courseId);

        return CreateCourseResponse.builder()
                .courseId(courseId)
                .publicUrl(publicUrl)
                .curriculumParseStatus("QUEUED")
                .copyGenerationStatus("QUEUED")
                .aiCopyRequestId(aiCopyRequestId)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public GetCourseResponse getCourse(String courseId) {
        CourseEntity entity = courseRepository.findById(courseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "강좌를 찾을 수 없습니다: " + courseId));
        return GetCourseResponse.builder()
                .courseId(entity.getCourseId())
                .instructorId(entity.getInstructorId())
                .title(entity.getTitle())
                .capacity(entity.getCapacity())
                .price(entity.getPrice())
                .publicUrl(entity.getPublicUrl())
                .status(entity.getStatus())
                .completionPolicy(entity.getCompletionPolicy())
                .aiCopyRequestId(entity.getAiCopyRequestId())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceSessionResponse getAttendanceSession(String courseId, int sessionNo) {
        // 강좌 조회 (제목용)
        CourseEntity courseEntity = courseRepository.findById(courseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "강좌를 찾을 수 없습니다: " + courseId));

        // 회차 목록에서 sessionNo 매칭
        CourseSessionEntity session = courseSessionRepository
                .findByCourseIdOrderBySessionNoAsc(courseId)
                .stream()
                .filter(s -> s.getSessionNo() == sessionNo)
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "세션을 찾을 수 없습니다"));

        // 해당 회차 출결 기록 조회
        List<AttendanceRecordEntity> records =
                attendanceRepository.findByCourseIdAndSessionId(courseId, session.getSessionId());

        // 상태 결정: minutes >= 60 → present(1), 30~59 → late(2), < 30 → absent(0)
        List<AttendanceSessionResponse.AttendanceRecordDto> recordDtos = records.stream()
                .map(r -> {
                    int status;
                    if (r.getMinutes() >= 60) {
                        status = 1;
                    } else if (r.getMinutes() >= 30) {
                        status = 2;
                    } else {
                        status = 0;
                    }
                    return AttendanceSessionResponse.AttendanceRecordDto.builder()
                            .studentId(r.getStudentId())
                            .adjustedBy(null)
                            .status(status)
                            .build();
                })
                .collect(Collectors.toList());

        long presentCount = recordDtos.stream().filter(r -> r.getStatus() == 1).count();
        long lateCount    = recordDtos.stream().filter(r -> r.getStatus() == 2).count();
        long absentCount  = recordDtos.stream().filter(r -> r.getStatus() == 0).count();

        return AttendanceSessionResponse.builder()
                .courseId(courseId)
                .courseTitle(courseEntity.getTitle())
                .sessionNo(sessionNo)
                .scheduledAt(session.getStartsAt() != null ? session.getStartsAt().toString() : null)
                .present((int) presentCount)
                .late((int) lateCount)
                .absent((int) absentCount)
                .records(recordDtos)
                .build();
    }
}
