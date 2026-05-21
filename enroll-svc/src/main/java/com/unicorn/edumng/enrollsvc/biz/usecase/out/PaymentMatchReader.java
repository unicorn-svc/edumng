package com.unicorn.edumng.enrollsvc.biz.usecase.out;

import com.unicorn.edumng.enrollsvc.biz.domain.PaymentMatch;

import java.util.List;
import java.util.Optional;

/**
 * 입금 매칭 조회 아웃바운드 UseCase
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface PaymentMatchReader {

    /**
     * 매칭 ID로 입금 매칭을 조회한다.
     *
     * @param matchId 매칭 ID
     * @return 입금 매칭 (없으면 empty)
     */
    Optional<PaymentMatch> findById(String matchId);

    /**
     * 강좌의 입금 매칭 목록을 조회한다.
     *
     * @param courseId 강좌 ID
     * @param status   상태 필터 (null이면 전체)
     * @return 매칭 목록
     */
    List<PaymentMatch> findByCourseId(String courseId, String status);

    /**
     * 거래 ID로 기존 매칭 존재 여부를 확인한다.
     *
     * @param transactionId 거래 ID
     * @return true if exists
     */
    boolean existsByTransactionId(String transactionId);
}
