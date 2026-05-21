package com.unicorn.edumng.enrollsvc.infra.gateway.entity;

import com.unicorn.edumng.enrollsvc.biz.domain.TransactionInbox;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.OffsetDateTime;
import java.util.Map;

/**
 * 거래내역 Inbox JPA 엔티티
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Entity
@Table(name = "transaction_inbox", schema = "enroll_svc",
        indexes = {
                @Index(name = "idx_transaction_inbox_processed", columnList = "processed, received_at")
        })
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionInboxEntity {

    @Id
    @Column(name = "inbox_id", length = 40)
    private String inboxId;

    @Column(name = "provider_transaction_id", length = 80, unique = true)
    private String providerTransactionId;

    @Column(name = "bank_code", length = 30, nullable = false)
    private String bankCode;

    @Column(name = "account_no_masked", length = 80, nullable = false)
    private String accountNoMasked;

    @Column(name = "depositor_name", length = 80, nullable = false)
    private String depositorName;

    @Column(name = "amount", nullable = false)
    private int amount;

    @Column(name = "memo", length = 255)
    private String memo;

    @Column(name = "transacted_at", nullable = false)
    private OffsetDateTime transactedAt;

    @Column(name = "signature_valid", nullable = false)
    private boolean signatureValid;

    @Column(name = "processed", nullable = false)
    private boolean processed;

    @Convert(converter = JsonMapConverter.class)
    @Column(name = "payload_json", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> payloadJson;

    @Column(name = "received_at", nullable = false)
    private OffsetDateTime receivedAt;

    @Column(name = "processed_at")
    private OffsetDateTime processedAt;

    /**
     * 도메인 모델로 변환
     */
    public TransactionInbox toDomain() {
        return TransactionInbox.builder()
                .inboxId(inboxId)
                .providerTransactionId(providerTransactionId)
                .bankCode(bankCode)
                .accountNoMasked(accountNoMasked)
                .depositorName(depositorName)
                .amount(amount)
                .memo(memo)
                .transactedAt(transactedAt)
                .signatureValid(signatureValid)
                .processed(processed)
                .payloadJson(payloadJson)
                .receivedAt(receivedAt)
                .processedAt(processedAt)
                .build();
    }

    /**
     * 도메인 모델로부터 엔티티 생성
     */
    public static TransactionInboxEntity fromDomain(TransactionInbox domain) {
        return TransactionInboxEntity.builder()
                .inboxId(domain.getInboxId())
                .providerTransactionId(domain.getProviderTransactionId())
                .bankCode(domain.getBankCode())
                .accountNoMasked(domain.getAccountNoMasked())
                .depositorName(domain.getDepositorName())
                .amount(domain.getAmount())
                .memo(domain.getMemo())
                .transactedAt(domain.getTransactedAt())
                .signatureValid(domain.isSignatureValid())
                .processed(domain.isProcessed())
                .payloadJson(domain.getPayloadJson())
                .receivedAt(domain.getReceivedAt())
                .processedAt(domain.getProcessedAt())
                .build();
    }
}
