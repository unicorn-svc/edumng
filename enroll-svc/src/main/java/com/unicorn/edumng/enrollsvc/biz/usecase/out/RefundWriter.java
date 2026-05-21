package com.unicorn.edumng.enrollsvc.biz.usecase.out;

import com.unicorn.edumng.enrollsvc.biz.domain.Refund;

import java.util.Optional;

/**
 * 환불 저장 아웃바운드 UseCase
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface RefundWriter {

    /**
     * 환불을 저장(신규 생성 또는 업데이트)한다.
     *
     * @param refund 저장할 환불
     * @return 저장된 환불
     */
    Refund save(Refund refund);

    /**
     * 신청 ID로 최근 환불 요청을 조회한다.
     *
     * @param enrollmentId 신청 ID
     * @return 환불 (없으면 empty)
     */
    Optional<Refund> findLatestByEnrollmentId(String enrollmentId);
}
