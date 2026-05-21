package com.unicorn.edumng.enrollsvc.infra.controller;

import com.unicorn.edumng.enrollsvc.biz.dto.response.SubmitEnrollmentResponse;
import com.unicorn.edumng.enrollsvc.biz.usecase.in.SubmitEnrollmentUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * EnrollmentController 단위 테스트 (standaloneSetup)
 *
 * <p>Spring Boot 4.x — @WebMvcTest 제거로 standaloneSetup() 방식 사용.
 * Security 필터 없이 Controller 비즈니스 로직, 유효성 검사, HTTP 응답만 검증한다.</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("EnrollmentController")
class EnrollmentControllerTest {

    @Mock
    SubmitEnrollmentUseCase submitEnrollmentUseCase;

    @InjectMocks
    EnrollmentController sut;

    MockMvc mockMvc;
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(sut)
                .build();
    }

    @Test
    @DisplayName("유효한 요청 시 201 Created와 enrollmentId를 반환한다")
    void submit_valid_request_returns_201() throws Exception {
        SubmitEnrollmentResponse response = SubmitEnrollmentResponse.builder()
                .enrollmentId("enr_test001")
                .status("RESERVED")
                .paymentGuide(SubmitEnrollmentResponse.PaymentGuideDto.builder()
                        .bankName("테스트뱅크")
                        .accountNumberMasked("0000-**-1111111")
                        .depositorName("홍길동")
                        .amount(79000)
                        .dueAt(OffsetDateTime.now().plusHours(48))
                        .build())
                .build();
        given(submitEnrollmentUseCase.submitEnrollment(any())).willReturn(response);

        mockMvc.perform(post("/api/v1/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "courseId": "crs_abc123",
                                  "studentName": "홍길동",
                                  "studentEmail": "hong@example.com",
                                  "phone": "010-1234-5678",
                                  "depositorName": "홍길동",
                                  "agreements": {
                                    "privacyRequired": true,
                                    "refundPolicy": true,
                                    "liveRecording": true,
                                    "marketing": false
                                  }
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.enrollmentId").value("enr_test001"))
                .andExpect(jsonPath("$.status").value("RESERVED"))
                .andExpect(jsonPath("$.paymentGuide.bankName").value("테스트뱅크"))
                .andExpect(jsonPath("$.paymentGuide.amount").value(79000));
    }

    @Test
    @DisplayName("courseId 누락 시 400 Bad Request를 반환한다")
    void submit_missing_courseId_returns_400() throws Exception {
        mockMvc.perform(post("/api/v1/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "studentName": "홍길동",
                                  "studentEmail": "hong@example.com",
                                  "depositorName": "홍길동",
                                  "agreements": {
                                    "privacyRequired": true,
                                    "refundPolicy": true,
                                    "liveRecording": true
                                  }
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(result ->
                        assertThat(result.getResolvedException())
                                .isInstanceOf(MethodArgumentNotValidException.class));
    }

    @Test
    @DisplayName("이메일 형식 오류 시 400 Bad Request를 반환한다")
    void submit_invalid_email_returns_400() throws Exception {
        mockMvc.perform(post("/api/v1/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "courseId": "crs_abc123",
                                  "studentName": "홍길동",
                                  "studentEmail": "not-an-email",
                                  "depositorName": "홍길동",
                                  "agreements": {
                                    "privacyRequired": true,
                                    "refundPolicy": true,
                                    "liveRecording": true
                                  }
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(result ->
                        assertThat(result.getResolvedException())
                                .isInstanceOf(MethodArgumentNotValidException.class));
    }

    @Test
    @DisplayName("agreements 누락 시 400 Bad Request를 반환한다")
    void submit_missing_agreements_returns_400() throws Exception {
        mockMvc.perform(post("/api/v1/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "courseId": "crs_abc123",
                                  "studentName": "홍길동",
                                  "studentEmail": "hong@example.com",
                                  "depositorName": "홍길동"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
}
