package com.unicorn.edumng.enrollsvc.biz.usecase.out;

import com.unicorn.edumng.enrollsvc.biz.domain.TransactionInbox;

import java.util.Optional;

/**
 * 거래내역 Inbox 저장 아웃바운드 UseCase
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface TransactionInboxWriter {

    /**
     * 거래내역 Inbox를 저장한다.
     *
     * @param inbox 저장할 Inbox
     * @return 저장된 Inbox
     */
    TransactionInbox save(TransactionInbox inbox);

    /**
     * Provider 거래 ID로 기존 Inbox를 조회한다.
     *
     * @param providerTransactionId Provider 거래 ID
     * @return 기존 Inbox (없으면 empty)
     */
    Optional<TransactionInbox> findByProviderTransactionId(String providerTransactionId);
}
