package com.unicorn.edumng.enrollsvc.biz.service;

import com.unicorn.edumng.common.exception.BusinessException;
import com.unicorn.edumng.common.exception.ErrorCode;
import com.unicorn.edumng.enrollsvc.biz.domain.StudentProfile;
import com.unicorn.edumng.enrollsvc.biz.dto.response.StudentProfileResponse;
import com.unicorn.edumng.enrollsvc.biz.usecase.in.GetStudentProfileUseCase;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.StudentProfileReader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 수강생 CRM Application Service
 *
 * <p>수강생 마스터 프로필 조회 UseCase를 구현한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StudentApplicationService implements GetStudentProfileUseCase {

    private final StudentProfileReader studentProfileReader;

    /**
     * 수강생 마스터·세그먼트 조회
     *
     * @param studentId 수강생 ID
     * @return 수강생 프로필
     */
    @Override
    @Transactional(readOnly = true)
    public StudentProfileResponse getStudentProfile(String studentId) {
        log.debug("수강생 프로필 조회: studentId={}", studentId);

        StudentProfile profile = studentProfileReader.findById(studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND,
                        "수강생을 찾을 수 없습니다: " + studentId));

        return StudentProfileResponse.builder()
                .studentId(profile.getStudentId())
                .name(profile.getName())
                .email(profile.getEmail())
                .totalEnrollments(profile.getTotalEnrollments())
                .completedCourses(profile.getCompletedCourses())
                .segments(profile.getSegments())
                .build();
    }
}
