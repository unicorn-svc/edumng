package com.unicorn.edumng.enrollsvc.biz.usecase.in;

import com.unicorn.edumng.enrollsvc.biz.dto.request.SubmitEnrollmentRequest;
import com.unicorn.edumng.enrollsvc.biz.dto.response.SubmitEnrollmentResponse;

/**
 * 수강신청 접수 UseCase (인바운드)
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface SubmitEnrollmentUseCase {

    /**
     * 공개 모집 페이지에서 수강신청을 접수한다.
     *
     * <p>정원 내이면 RESERVED, 초과이면 WAITLISTED 상태로 생성된다.</p>
     *
     * @param request 수강신청 요청
     * @return 신청 접수 결과
     */
    SubmitEnrollmentResponse submitEnrollment(SubmitEnrollmentRequest request);
}
