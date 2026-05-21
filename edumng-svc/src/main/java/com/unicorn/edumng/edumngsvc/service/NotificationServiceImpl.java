package com.unicorn.edumng.edumngsvc.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.unicorn.edumng.edumngsvc.dto.request.NotificationRequestDto;
import com.unicorn.edumng.edumngsvc.dto.response.NotificationResponse;
import com.unicorn.edumng.edumngsvc.repository.entity.NotificationRequestEntity;
import com.unicorn.edumng.edumngsvc.repository.jpa.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * 알림 서비스 구현체
 *
 * <p>다채널(이메일/SMS/알림톡/Discord) 알림 발송 요청을 처리한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final ObjectMapper objectMapper;

    /**
     * 다채널 알림 발송 요청 — QUEUED 상태로 저장 후 비동기 발송
     */
    @Override
    @Transactional
    public NotificationResponse requestNotification(NotificationRequestDto request) {
        log.info("알림 발송 요청: instructorId={}, template={}", request.getInstructorId(), request.getTemplateKey());

        String requestId = "ntf_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        try {
            String channelsJson = objectMapper.writeValueAsString(
                    request.getChannels() != null ? request.getChannels() : java.util.List.of("EMAIL", "DISCORD"));
            String recipientsJson = objectMapper.writeValueAsString(request.getRecipients());

            NotificationRequestEntity entity = NotificationRequestEntity.builder()
                    .requestId(requestId)
                    .instructorId(request.getInstructorId())
                    .templateKey(request.getTemplateKey())
                    .channels(channelsJson)
                    .recipients(recipientsJson)
                    .status("QUEUED")
                    .build();
            notificationRepository.save(entity);

        } catch (Exception e) {
            log.error("알림 요청 저장 실패: {}", e.getMessage(), e);
        }

        log.info("알림 발송 접수: requestId={}", requestId);

        return NotificationResponse.builder()
                .requestId(requestId)
                .status("QUEUED")
                .build();
    }
}
