package com.unicorn.edumng.enrollsvc.infra.gateway.entity;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Map;

/**
 * Map&lt;String, Boolean&gt; ↔ JSON 문자열 JPA 컨버터
 *
 * <p>수강신청 동의 항목(agreements) jsonb 컬럼에 사용한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Converter
public class JsonBooleanMapConverter implements AttributeConverter<Map<String, Boolean>, String> {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Override
    public String convertToDatabaseColumn(Map<String, Boolean> attribute) {
        if (attribute == null) {
            return "{}";
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(attribute);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Map을 JSON으로 변환 실패", e);
        }
    }

    @Override
    public Map<String, Boolean> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return Map.of();
        }
        try {
            return OBJECT_MAPPER.readValue(dbData, new TypeReference<Map<String, Boolean>>() {});
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("JSON을 Map으로 변환 실패: " + dbData, e);
        }
    }
}
