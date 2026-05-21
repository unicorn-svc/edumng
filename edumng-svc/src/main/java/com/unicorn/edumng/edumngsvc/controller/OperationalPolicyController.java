package com.unicorn.edumng.edumngsvc.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Builder;
import lombok.Data;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 강사 운영 정책(세션 길이·폐강 기준·환불 정책·입금 기한) 관리
 *
 * <p>현재는 in-memory 저장. 추후 instructor_operational_policy 테이블로 영속화한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Tag(name = "Operational Policy", description = "강사 운영 정책")
@RestController
@RequestMapping("/api/v1/instructors")
public class OperationalPolicyController {

    private final Map<String, OperationalPolicy> store = new ConcurrentHashMap<>();

    private static OperationalPolicy defaults() {
        return OperationalPolicy.builder()
                .sessionDurationMin(90)
                .minSeatsToOpen(10)
                .refundPolicy("DIGITAL_7DAYS")
                .paymentDeadlineDays(2)
                .build();
    }

    @Operation(summary = "운영 정책 조회")
    @GetMapping("/{instructorId}/operational-policy")
    public ResponseEntity<OperationalPolicy> get(@PathVariable String instructorId) {
        return ResponseEntity.ok(store.getOrDefault(instructorId, defaults()));
    }

    @Operation(summary = "운영 정책 저장")
    @PutMapping("/{instructorId}/operational-policy")
    public ResponseEntity<OperationalPolicy> put(
            @PathVariable String instructorId,
            @RequestBody OperationalPolicy policy) {
        store.put(instructorId, policy);
        return ResponseEntity.ok(policy);
    }

    @Data
    @Builder
    public static class OperationalPolicy {
        private Integer sessionDurationMin;
        private Integer minSeatsToOpen;
        private String refundPolicy;
        private Integer paymentDeadlineDays;
    }
}
