package com.unicorn.edumng.enrollsvc.biz.domain;

import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * 거래내역 Inbox 도메인 모델
 *
 * <p>거래내역 Gateway 웹훅의 원본 데이터와 처리 상태를 관리한다.</p>
 * <p>Inbox 패턴으로 멱등성과 서명 검증 결과를 저장한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class TransactionInbox {

    /** Inbox ID */
    private String inboxId;

    /** Provider 거래 ID (유니크) */
    private String providerTransactionId;

    /** 은행 코드 */
    private String bankCode;

    /** 마스킹 계좌번호 */
    private String accountNoMasked;

    /** 입금자명 */
    private String depositorName;

    /** 입금액 */
    private int amount;

    /** 거래 메모 */
    private String memo;

    /** 거래 시각 */
    private OffsetDateTime transactedAt;

    /** 서명 검증 결과 */
    private boolean signatureValid;

    /** 처리 여부 */
    private boolean processed;

    /** 원본 Payload */
    private Map<String, Object> payloadJson;

    /** 수신 시각 */
    private OffsetDateTime receivedAt;

    /** 처리 완료 시각 */
    private OffsetDateTime processedAt;

    /**
     * 처리 완료 상태로 전환
     *
     * @return 처리 완료 상태의 TransactionInbox
     */
    public TransactionInbox markProcessed() {
        return TransactionInbox.builder()
                .inboxId(this.inboxId)
                .providerTransactionId(this.providerTransactionId)
                .bankCode(this.bankCode)
                .accountNoMasked(this.accountNoMasked)
                .depositorName(this.depositorName)
                .amount(this.amount)
                .memo(this.memo)
                .transactedAt(this.transactedAt)
                .signatureValid(this.signatureValid)
                .processed(true)
                .payloadJson(this.payloadJson)
                .receivedAt(this.receivedAt)
                .processedAt(OffsetDateTime.now())
                .build();
    }

    /**
     * 중복 거래 여부 확인
     *
     * @return true if already processed
     */
    public boolean isDuplicate() {
        return this.processed;
    }
}
