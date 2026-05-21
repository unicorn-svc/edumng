package com.unicorn.edumng.edumngsvc.controller;

import com.unicorn.edumng.edumngsvc.config.RedisSseConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;

/**
 * 콕핏 실시간 이벤트 컨트롤러
 *
 * <p>SSE(Server-Sent Events)를 통해 콕핏 실시간 업데이트를 스트리밍한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Tag(name = "Cockpit", description = "강사 콕핏 API")
@RestController
@RequestMapping("/api/v1/cockpit")
@RequiredArgsConstructor
public class CockpitEventController {

    /** SSE 연결 timeout 60분 — 이후 클라이언트가 자동 재연결 */
    private static final long SSE_TIMEOUT_MS = 60L * 60_000L;

    private final RedisSseConfig redisSseConfig;

    /**
     * 콕핏 실시간 이벤트 스트림 (SSE) — Redis Pub/Sub 기반.
     *
     * <p>채널 `instructor:{instructorId}:updates`에 publish 되는 메시지를
     * 해당 강사의 emitter로 push 한다.</p>
     *
     * @param instructorId 강사 ID
     * @return SSE 스트림
     */
    @Operation(summary = "콕핏 이벤트 스트림", description = "콕핏 실시간 업데이트를 SSE로 스트리밍한다.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping(value = "/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamEvents(
            @Parameter(description = "강사 ID") @RequestParam String instructorId) {
        log.info("콕핏 SSE 연결: instructorId={}", instructorId);

        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        redisSseConfig.getEmitters().put(instructorId, emitter);

        emitter.onCompletion(() -> redisSseConfig.getEmitters().remove(instructorId));
        emitter.onTimeout(() -> {
            log.debug("콕핏 SSE 타임아웃: instructorId={}", instructorId);
            redisSseConfig.getEmitters().remove(instructorId);
        });
        emitter.onError(e -> {
            log.debug("콕핏 SSE 에러: instructorId={}, cause={}", instructorId, e.getMessage());
            redisSseConfig.getEmitters().remove(instructorId);
        });

        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data("{\"instructorId\":\"" + instructorId + "\",\"status\":\"connected\"}"));
        } catch (IOException e) {
            log.warn("초기 SSE 이벤트 전송 실패: instructorId={}", instructorId);
            emitter.completeWithError(e);
        }

        return emitter;
    }
}
