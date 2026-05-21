package com.unicorn.edumng.edumngsvc.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Redis Pub/Sub 기반 콕핏 실시간 SSE 인프라
 *
 * <p>채널 `instructor:{instructorId}:updates`를 구독하고, 메시지 수신 시
 * 해당 instructor 의 SseEmitter에 push 한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class RedisSseConfig {

    /** instructor -> SseEmitter 매핑 (싱글톤 in-memory store) */
    private final Map<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    public Map<String, SseEmitter> getEmitters() {
        return emitters;
    }

    @Bean
    public RedisMessageListenerContainer redisMessageListenerContainer(
            RedisConnectionFactory connectionFactory) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);

        MessageListener listener = (message, pattern) -> {
            String channel = new String(message.getChannel(), StandardCharsets.UTF_8);
            String body = new String(message.getBody(), StandardCharsets.UTF_8);
            String[] parts = channel.split(":");
            if (parts.length < 3) return;
            String instructorId = parts[1];
            SseEmitter emitter = emitters.get(instructorId);
            if (emitter == null) return;
            try {
                emitter.send(SseEmitter.event().name("update").data(body));
            } catch (IOException e) {
                log.debug("SSE 전송 실패, emitter 제거: instructorId={}", instructorId);
                emitters.remove(instructorId);
                emitter.completeWithError(e);
            }
        };
        container.addMessageListener(listener, new PatternTopic("instructor:*:updates"));
        return container;
    }

    @Bean
    public StringRedisTemplate stringRedisTemplate(RedisConnectionFactory connectionFactory) {
        return new StringRedisTemplate(connectionFactory);
    }
}
