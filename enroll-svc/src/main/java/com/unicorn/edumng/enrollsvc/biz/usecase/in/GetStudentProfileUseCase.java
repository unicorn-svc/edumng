package com.unicorn.edumng.enrollsvc.biz.usecase.in;

import com.unicorn.edumng.enrollsvc.biz.dto.response.StudentProfileResponse;

/**
 * 수강생 마스터 프로필 조회 UseCase (인바운드)
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface GetStudentProfileUseCase {

    /**
     * 수강생 마스터·세그먼트를 조회한다.
     *
     * @param studentId 수강생 ID
     * @return 수강생 프로필
     */
    StudentProfileResponse getStudentProfile(String studentId);
}
