package com.unicorn.edumng.edumngsvc.controller;

import com.unicorn.edumng.common.security.UserPrincipal;
import com.unicorn.edumng.edumngsvc.client.AiSvcClient;
import com.unicorn.edumng.edumngsvc.client.dto.CurriculumParseRequest;
import com.unicorn.edumng.edumngsvc.client.dto.CurriculumParseResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 커리큘럼 파싱 컨트롤러 — 파일 업로드 후 ai-svc 호출하여 회차 목록 자동 생성
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Tag(name = "Curriculum", description = "커리큘럼 파일 파싱")
@RestController
@RequestMapping("/api/v1/curriculum")
@RequiredArgsConstructor
public class CurriculumParseController {

    private final AiSvcClient aiSvcClient;

    @Operation(summary = "파일 ID 기반 커리큘럼 파싱",
            description = "이미 업로드된 파일 ID로 ai-svc를 호출하여 회차 목록을 추출한다.")
    @PostMapping("/parse-by-file")
    public ResponseEntity<CurriculumParseResponse> parseByFile(
            @RequestParam String fileId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String instructorId = (auth != null && auth.getPrincipal() instanceof UserPrincipal up)
                ? up.userId()
                : "anonymous";

        log.info("커리큘럼 파싱 요청: fileId={}, instructorId={}", fileId, instructorId);

        CurriculumParseRequest request = CurriculumParseRequest.builder()
                .fileId(fileId)
                .instructorId(instructorId)
                .build();
        CurriculumParseResponse response = aiSvcClient.parseCurriculum(request);
        return ResponseEntity.ok(response);
    }
}
