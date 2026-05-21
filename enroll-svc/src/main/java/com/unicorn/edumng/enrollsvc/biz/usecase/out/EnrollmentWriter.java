package com.unicorn.edumng.enrollsvc.biz.usecase.out;

import com.unicorn.edumng.enrollsvc.biz.domain.Enrollment;

/**
 * 수강신청 저장 아웃바운드 UseCase
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface EnrollmentWriter {

    /**
     * 수강신청을 저장(신규 생성 또는 업데이트)한다.
     *
     * @param enrollment 저장할 수강신청
     * @return 저장된 수강신청
     */
    Enrollment save(Enrollment enrollment);
}
