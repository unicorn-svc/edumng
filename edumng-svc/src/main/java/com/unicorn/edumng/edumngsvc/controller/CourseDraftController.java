package com.unicorn.edumng.edumngsvc.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Builder;
import lombok.Getter;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 강좌 임시저장 컨트롤러
 *
 * <p>강좌 등록 폼의 in-progress 데이터를 저장·복원한다.
 * 현재는 in-memory 저장소를 사용하며 추후 course_draft 테이블로 영속화한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Tag(name = "Course Draft", description = "강좌 임시저장")
@RestController
@RequestMapping("/api/v1/courses/drafts")
public class CourseDraftController {

    private final Map<String, DraftRecord> drafts = new ConcurrentHashMap<>();

    @Operation(summary = "임시저장 생성", description = "강좌 등록 진행 상태를 임시 저장한다.")
    @PostMapping
    public ResponseEntity<DraftRecord> createDraft(@RequestBody Map<String, Object> payload) {
        String draftId = "drft_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        DraftRecord record = DraftRecord.builder()
                .draftId(draftId)
                .payload(payload)
                .savedAt(OffsetDateTime.now().toString())
                .build();
        drafts.put(draftId, record);
        return ResponseEntity.ok(record);
    }

    @Operation(summary = "임시저장 조회", description = "임시저장된 강좌 등록 데이터를 조회한다.")
    @GetMapping("/{draftId}")
    public ResponseEntity<DraftRecord> getDraft(@PathVariable String draftId) {
        DraftRecord record = drafts.get(draftId);
        if (record == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(record);
    }

    @Getter
    @Builder
    public static class DraftRecord {
        private String draftId;
        private Map<String, Object> payload;
        private String savedAt;
    }
}
