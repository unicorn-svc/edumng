package com.unicorn.edumng.enrollsvc.biz.usecase.out;

import com.unicorn.edumng.enrollsvc.biz.domain.PaymentMatch;

/**
 * 입금 매칭 저장 아웃바운드 UseCase
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface PaymentMatchWriter {

    /**
     * 입금 매칭을 저장(신규 생성 또는 업데이트)한다.
     *
     * @param paymentMatch 저장할 입금 매칭
     * @return 저장된 입금 매칭
     */
    PaymentMatch save(PaymentMatch paymentMatch);
}
