package com.unicorn.edumng.edumngsvc.repository.entity;

import com.unicorn.edumng.common.entity.BaseTimeEntity;
import com.unicorn.edumng.edumngsvc.domain.Subscription;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.*;

import java.time.OffsetDateTime;

/**
 * 구독 JPA 엔티티
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Entity
@Table(name = "subscription", schema = "edumng_svc")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionEntity extends BaseTimeEntity {

    @Id
    @Column(name = "subscription_id", length = 40)
    private String subscriptionId;

    @Column(name = "instructor_id", length = 40, nullable = false)
    private String instructorId;

    @Column(name = "plan", length = 20, nullable = false)
    private String plan;

    @Column(name = "status", length = 20, nullable = false)
    private String status;

    @Column(name = "next_billing_at")
    private OffsetDateTime nextBillingAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "usage_snapshot", columnDefinition = "jsonb")
    private String usageSnapshot;

    /**
     * 도메인 객체로 변환
     */
    public Subscription toDomain() {
        return Subscription.builder()
                .subscriptionId(subscriptionId)
                .instructorId(instructorId)
                .plan(plan)
                .status(status)
                .nextBillingAt(nextBillingAt)
                .usageSnapshot(usageSnapshot)
                .build();
    }

    /**
     * 도메인 객체에서 엔티티 생성
     */
    public static SubscriptionEntity fromDomain(Subscription domain) {
        return SubscriptionEntity.builder()
                .subscriptionId(domain.getSubscriptionId())
                .instructorId(domain.getInstructorId())
                .plan(domain.getPlan())
                .status(domain.getStatus())
                .nextBillingAt(domain.getNextBillingAt())
                .usageSnapshot(domain.getUsageSnapshot())
                .build();
    }
}
