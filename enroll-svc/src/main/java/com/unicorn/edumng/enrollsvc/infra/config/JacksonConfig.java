package com.unicorn.edumng.enrollsvc.infra.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Jackson ObjectMapper 설정
 *
 * <p>Java 8 날짜/시간 타입 직렬화 지원 및 공통 설정을 적용한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Configuration
public class JacksonConfig {

    /**
     * ObjectMapper 빈 등록
     *
     * @return 설정이 적용된 ObjectMapper
     */
    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }
}
