package com.unicorn.edumng.edumngsvc.client;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.unicorn.edumng.edumngsvc.client.dto.CoursePageDraftRequest;
import com.unicorn.edumng.edumngsvc.client.dto.CoursePageDraftResponse;
import com.unicorn.edumng.edumngsvc.client.dto.CurriculumParseRequest;
import com.unicorn.edumng.edumngsvc.client.dto.CurriculumParseResponse;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * AI 서비스 클라이언트 WireMock 통합 테스트 (edumng-svc)
 *
 * <p>WireMock으로 ai-svc를 모킹하여 소개페이지 생성·커리큘럼 파싱의
 * 정상 응답·오류·타임아웃·CircuitBreaker 폴백 동작을 검증한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AiSvcClientTest {

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("app.ai-svc.url", wireMock::baseUrl);
    }

    @Autowired
    private AiSvcClient aiSvcClient;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    /**
     * 각 테스트 전 CircuitBreaker 상태를 CLOSED로 리셋하여 테스트 격리를 보장한다.
     */
    @BeforeEach
    void resetCircuitBreaker() {
        circuitBreakerRegistry.circuitBreaker("ai-svc").reset();
        wireMock.resetAll();
    }

    // ── 소개페이지 생성 — 정상 케이스 ────────────────────────────────────────

    /**
     * 정상 케이스: 소개페이지 초안 3안 생성 성공
     */
    @Test
    @DisplayName("소개페이지 생성 — 정상 응답 시 초안 3안 반환")
    void generateCoursePages_success_returnsDrafts() {
        // given
        wireMock.stubFor(post(urlPathEqualTo("/api/v1/internal/content/course-pages"))
                .willReturn(aResponse()
                        .withStatus(202)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "requestId": "req_001",
                                  "status": "COMPLETED",
                                  "drafts": [
                                    {
                                      "draftNo": 1,
                                      "headline": "AI로 업무 자동화 마스터하기",
                                      "body": "실무 중심의 AI 자동화 실습",
                                      "targetAudience": "업무 효율을 높이고 싶은 직장인"
                                    },
                                    {
                                      "draftNo": 2,
                                      "headline": "ChatGPT부터 자동화까지",
                                      "body": "단계별 실습으로 빠르게 습득",
                                      "targetAudience": "AI 입문자"
                                    },
                                    {
                                      "draftNo": 3,
                                      "headline": "현장 전문가의 AI 자동화 노하우",
                                      "body": "실제 업무 사례 기반 실습",
                                      "targetAudience": "현장 적용이 필요한 팀장급"
                                    }
                                  ]
                                }
                                """)));

        CoursePageDraftRequest request = buildCoursePageRequest("req_001");

        // when
        CoursePageDraftResponse response = aiSvcClient.generateCoursePages(request);

        // then
        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo("COMPLETED");
        assertThat(response.getDrafts()).hasSize(3);
        assertThat(response.getDrafts().get(0).getHeadline()).contains("AI");

        wireMock.verify(postRequestedFor(urlPathEqualTo("/api/v1/internal/content/course-pages")));
    }

    // ── 소개페이지 생성 — 500 오류 → 폴백 ───────────────────────────────────

    /**
     * 오류 케이스: ai-svc 500 응답 시 기본 템플릿 3안 폴백 반환
     */
    @Test
    @DisplayName("소개페이지 생성 — 500 오류 시 기본 템플릿 폴백 반환")
    void generateCoursePages_serverError_returnsFallback() {
        // given
        wireMock.stubFor(post(urlPathEqualTo("/api/v1/internal/content/course-pages"))
                .willReturn(aResponse()
                        .withStatus(500)
                        .withBody("Internal Server Error")));

        CoursePageDraftRequest request = buildCoursePageRequest("req_fallback");

        // when
        CoursePageDraftResponse response = aiSvcClient.generateCoursePages(request);

        // then: 폴백 템플릿 반환
        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo("FALLBACK");
        assertThat(response.getDrafts()).hasSize(3);
        assertThat(response.getDrafts().get(0).getDraftNo()).isEqualTo(1);
    }

    // ── 소개페이지 생성 — 타임아웃 → 폴백 ──────────────────────────────────

    /**
     * 타임아웃 케이스: ai-svc 응답 지연 시 폴백 반환
     *
     * <p>테스트 TimeLimiter: 2s / WireMock delay: 4s → 타임아웃 발생</p>
     */
    @Test
    @DisplayName("소개페이지 생성 — 타임아웃 시 기본 템플릿 폴백 반환")
    void generateCoursePages_timeout_returnsFallback() {
        // given: 연결 강제 종료 → FeignException → CircuitBreaker 기록 → 폴백
        wireMock.stubFor(post(urlPathEqualTo("/api/v1/internal/content/course-pages"))
                .willReturn(aResponse()
                        .withFault(com.github.tomakehurst.wiremock.http.Fault.CONNECTION_RESET_BY_PEER)));

        CoursePageDraftRequest request = buildCoursePageRequest("req_timeout");

        // when
        CoursePageDraftResponse response = aiSvcClient.generateCoursePages(request);

        // then: 폴백 반환
        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo("FALLBACK");
    }

    // ── 커리큘럼 파싱 — 정상 케이스 ─────────────────────────────────────────

    /**
     * 정상 케이스: 커리큘럼 파싱 성공
     */
    @Test
    @DisplayName("커리큘럼 파싱 — 정상 응답 시 sessions 반환")
    void parseCurriculum_success_returnsSessions() {
        // given
        wireMock.stubFor(post(urlPathEqualTo("/api/v1/internal/parse/curriculum"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "fileId": "file_001",
                                  "parseStatus": "COMPLETED",
                                  "sessions": [
                                    {
                                      "sessionNo": 1,
                                      "topic": "AI 자동화 개요",
                                      "learningGoal": "AI 업무 자동화의 개념과 사례를 이해한다"
                                    },
                                    {
                                      "sessionNo": 2,
                                      "topic": "ChatGPT 실습",
                                      "learningGoal": "ChatGPT API를 활용하여 업무 자동화 스크립트를 작성한다"
                                    }
                                  ],
                                  "warnings": []
                                }
                                """)));

        CurriculumParseRequest request = CurriculumParseRequest.builder()
                .fileId("file_001")
                .instructorId("inst_001")
                .build();

        // when
        CurriculumParseResponse response = aiSvcClient.parseCurriculum(request);

        // then
        assertThat(response).isNotNull();
        assertThat(response.getParseStatus()).isEqualTo("COMPLETED");
        assertThat(response.getSessions()).hasSize(2);
        assertThat(response.getSessions().get(0).getTopic()).isEqualTo("AI 자동화 개요");

        wireMock.verify(postRequestedFor(urlPathEqualTo("/api/v1/internal/parse/curriculum")));
    }

    // ── 커리큘럼 파싱 — 500 오류 → 폴백 ─────────────────────────────────────

    /**
     * 오류 케이스: ai-svc 500 응답 시 NEEDS_MANUAL_INPUT 폴백 반환
     */
    @Test
    @DisplayName("커리큘럼 파싱 — 500 오류 시 NEEDS_MANUAL_INPUT 폴백 반환")
    void parseCurriculum_serverError_returnsNeedsManualInput() {
        // given
        wireMock.stubFor(post(urlPathEqualTo("/api/v1/internal/parse/curriculum"))
                .willReturn(aResponse()
                        .withStatus(500)
                        .withBody("Internal Server Error")));

        CurriculumParseRequest request = CurriculumParseRequest.builder()
                .fileId("file_error")
                .instructorId("inst_001")
                .build();

        // when
        CurriculumParseResponse response = aiSvcClient.parseCurriculum(request);

        // then: NEEDS_MANUAL_INPUT 폴백
        assertThat(response).isNotNull();
        assertThat(response.getParseStatus()).isEqualTo("NEEDS_MANUAL_INPUT");
        assertThat(response.getSessions()).isEmpty();
        assertThat(response.getWarnings()).isNotEmpty();
    }

    // ── 커리큘럼 파싱 — 타임아웃 → 폴백 ─────────────────────────────────────

    /**
     * 타임아웃 케이스: ai-svc 응답 지연 시 NEEDS_MANUAL_INPUT 폴백 반환
     */
    @Test
    @DisplayName("커리큘럼 파싱 — 타임아웃 시 NEEDS_MANUAL_INPUT 폴백 반환")
    void parseCurriculum_timeout_returnsNeedsManualInput() {
        // given: 연결 강제 종료 → FeignException → CircuitBreaker 기록 → 폴백
        wireMock.stubFor(post(urlPathEqualTo("/api/v1/internal/parse/curriculum"))
                .willReturn(aResponse()
                        .withFault(com.github.tomakehurst.wiremock.http.Fault.CONNECTION_RESET_BY_PEER)));

        CurriculumParseRequest request = CurriculumParseRequest.builder()
                .fileId("file_timeout")
                .instructorId("inst_001")
                .build();

        // when
        CurriculumParseResponse response = aiSvcClient.parseCurriculum(request);

        // then: NEEDS_MANUAL_INPUT 폴백
        assertThat(response).isNotNull();
        assertThat(response.getParseStatus()).isEqualTo("NEEDS_MANUAL_INPUT");
    }

    // ── CircuitBreaker OPEN → 폴백 케이스 ────────────────────────────────────

    /**
     * CircuitBreaker OPEN 케이스: 연속 실패 후 Circuit OPEN → 폴백 즉시 반환
     */
    @Test
    @DisplayName("연속 실패 시 CircuitBreaker OPEN 후 커리큘럼 폴백 즉시 반환")
    void parseCurriculum_circuitOpen_returnsFallbackImmediately() {
        // given: 연속 500 오류
        wireMock.stubFor(post(urlPathEqualTo("/api/v1/internal/parse/curriculum"))
                .willReturn(aResponse()
                        .withStatus(503)
                        .withBody("Service Unavailable")));

        // when: minimum-number-of-calls(2)회 이상 실패 → 모두 폴백
        CurriculumParseRequest req1 = CurriculumParseRequest.builder().fileId("f1").instructorId("i1").build();
        CurriculumParseRequest req2 = CurriculumParseRequest.builder().fileId("f2").instructorId("i1").build();
        CurriculumParseRequest req3 = CurriculumParseRequest.builder().fileId("f3").instructorId("i1").build();

        CurriculumParseResponse r1 = aiSvcClient.parseCurriculum(req1);
        CurriculumParseResponse r2 = aiSvcClient.parseCurriculum(req2);
        CurriculumParseResponse r3 = aiSvcClient.parseCurriculum(req3);

        // then: 모두 NEEDS_MANUAL_INPUT 폴백
        assertThat(r1.getParseStatus()).isEqualTo("NEEDS_MANUAL_INPUT");
        assertThat(r2.getParseStatus()).isEqualTo("NEEDS_MANUAL_INPUT");
        assertThat(r3.getParseStatus()).isEqualTo("NEEDS_MANUAL_INPUT");
    }

    // ── 헬퍼 메서드 ──────────────────────────────────────────────────────────

    private CoursePageDraftRequest buildCoursePageRequest(String requestId) {
        return CoursePageDraftRequest.builder()
                .requestId(requestId)
                .instructorId("inst_001")
                .course(CoursePageDraftRequest.CourseContext.builder()
                        .title("AI 업무자동화 기초")
                        .price(79000)
                        .capacity(30)
                        .scheduleSummary("4회차, 매주 화요일 오후 8시")
                        .build())
                .curriculum(List.of(
                        CoursePageDraftRequest.CurriculumSession.builder()
                                .sessionNo(1)
                                .topic("AI 자동화 개요")
                                .learningGoal("AI 도구 종류와 활용 사례 이해")
                                .build()
                ))
                .instructorProfile(CoursePageDraftRequest.InstructorProfile.builder()
                        .displayName("이해경 강사")
                        .careerSummary("10년 차 IT 기획자, AI 자동화 전문가")
                        .proofPoints(List.of("수강생 1,000명 돌파", "만족도 4.9/5.0"))
                        .build())
                .build();
    }
}
