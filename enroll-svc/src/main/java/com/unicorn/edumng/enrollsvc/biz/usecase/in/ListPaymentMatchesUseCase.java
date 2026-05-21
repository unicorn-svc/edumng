package com.unicorn.edumng.enrollsvc.biz.usecase.in;

import com.unicorn.edumng.enrollsvc.biz.dto.response.PaymentMatchListResponse;

/**
 * 입금 매칭 후보 목록 조회 UseCase (인바운드)
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface ListPaymentMatchesUseCase {

    /**
     * 강좌별 입금 매칭 후보 목록을 조회한다.
     *
     * @param courseId 강좌 ID
     * @param status   매칭 상태 필터 (null이면 전체)
     * @return 매칭 후보 목록
     */
    PaymentMatchListResponse listPaymentMatches(String courseId, String status);
}
