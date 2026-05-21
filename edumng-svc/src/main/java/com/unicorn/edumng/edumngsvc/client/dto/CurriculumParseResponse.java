package com.unicorn.edumng.edumngsvc.client.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 커리큘럼 파싱 응답 DTO
 *
 * <p>ai-svc CurriculumParseResponse 스키마와 일치한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CurriculumParseResponse {

    /** 파일 ID */
    private String fileId;

    /** 파싱 상태 (COMPLETED, NEEDS_MANUAL_INPUT) */
    private String parseStatus;

    /** 강좌 생성 폼에 자동 채움 가능한 기본 정보 */
    private BasicInfo basicInfo;

    /** 파싱된 회차 목록 */
    private List<CurriculumSession> sessions;

    /** 경고 메시지 목록 */
    private List<String> warnings;

    /**
     * 파싱된 커리큘럼 회차
     */
    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CurriculumSession {

        /** 회차 번호 */
        private int sessionNo;

        /** 주제 */
        private String topic;

        /** 학습 목표 */
        private String learningGoal;

        /** 일차 라벨 (예: 1일차) */
        private String dayLabel;

        /** 세부 내용 */
        private String detail;

        /** 주요 실습 및 결과물 */
        private String practice;

        /** 진행 시간(분) */
        private Integer durationMin;
    }

    /**
     * 엑셀 메타 영역에서 추출한 기본 정보
     */
    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BasicInfo {

        /** 강의명 후보 */
        private String title;

        /** 교육 목표 */
        private String educationGoal;

        /** 추천 수강 대상 */
        private String targetAudience;

        /** 필요 선수지식 */
        private String prerequisite;

        /** 회차 수 */
        private Integer sessionCount;

        /** 총 교육 시수 */
        private Double totalDurationHours;

        /** 강의 키워드 */
        private List<String> keywords;
    }
}
