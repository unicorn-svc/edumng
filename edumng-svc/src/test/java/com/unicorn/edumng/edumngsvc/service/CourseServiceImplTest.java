package com.unicorn.edumng.edumngsvc.service;

import com.unicorn.edumng.common.exception.BusinessException;
import com.unicorn.edumng.edumngsvc.dto.request.CreateCourseRequest;
import com.unicorn.edumng.edumngsvc.dto.response.CreateCourseResponse;
import com.unicorn.edumng.edumngsvc.repository.entity.CourseEntity;
import com.unicorn.edumng.edumngsvc.repository.entity.InstructorEntity;
import com.unicorn.edumng.edumngsvc.repository.jpa.CourseRepository;
import com.unicorn.edumng.edumngsvc.repository.jpa.CourseSessionRepository;
import com.unicorn.edumng.edumngsvc.repository.jpa.InstructorRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

/**
 * CourseServiceImpl 단위 테스트
 *
 * @author 데브-백
 * @since 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class CourseServiceImplTest {

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private CourseSessionRepository courseSessionRepository;

    @Mock
    private InstructorRepository instructorRepository;

    @InjectMocks
    private CourseServiceImpl courseService;

    @Test
    @DisplayName("강사가 존재하면 강좌를 생성하고 courseId를 반환한다")
    void createCourse_validInstructor_returnsCourseId() {
        // given
        InstructorEntity instructor = InstructorEntity.builder()
                .instructorId("inst_001")
                .email("teacher@example.com")
                .instructorName("김강사")
                .businessNo("111-22-33333")
                .taxType("GENERAL")
                .onboardingStatus("COMPLETED")
                .bankCredential("{}")
                .termsProfile("{}")
                .instructorProfiles("[]")
                .build();
        given(instructorRepository.findById("inst_001")).willReturn(Optional.of(instructor));
        given(courseRepository.save(any(CourseEntity.class))).willAnswer(inv -> inv.getArgument(0));

        CreateCourseRequest request = buildCourseRequest("inst_001", "Spring Boot 기초", 20, 79000);

        // when
        CreateCourseResponse response = courseService.createCourse(request);

        // then
        assertThat(response.getCourseId()).isNotBlank().startsWith("crs_");
        assertThat(response.getPublicUrl()).contains(response.getCourseId());
        assertThat(response.getCurriculumParseStatus()).isEqualTo("QUEUED");
        assertThat(response.getCopyGenerationStatus()).isEqualTo("QUEUED");
    }

    @Test
    @DisplayName("존재하지 않는 강사로 강좌 생성 시 BusinessException이 발생한다")
    void createCourse_unknownInstructor_throwsBusinessException() {
        // given
        given(instructorRepository.findById("inst_unknown")).willReturn(Optional.empty());
        CreateCourseRequest request = buildCourseRequest("inst_unknown", "Test Course", 10, 50000);

        // when & then
        assertThatThrownBy(() -> courseService.createCourse(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("inst_unknown");
    }

    @Test
    @DisplayName("강좌 생성 시 회차가 있으면 CourseSession도 저장된다")
    void createCourse_withSessions_savesSessionEntities() {
        // given
        InstructorEntity instructor = InstructorEntity.builder()
                .instructorId("inst_002")
                .email("teacher2@example.com")
                .instructorName("이강사")
                .businessNo("222-33-44444")
                .taxType("GENERAL")
                .onboardingStatus("COMPLETED")
                .bankCredential("{}")
                .termsProfile("{}")
                .instructorProfiles("[]")
                .build();
        given(instructorRepository.findById("inst_002")).willReturn(Optional.of(instructor));
        given(courseRepository.save(any())).willAnswer(inv -> inv.getArgument(0));
        given(courseSessionRepository.save(any())).willAnswer(inv -> inv.getArgument(0));

        CreateCourseRequest request = buildCourseRequestWithSessions("inst_002", "AI 실전", 15, 99000, 3);

        // when
        courseService.createCourse(request);

        // then — session 3개 저장 확인
        verify(courseSessionRepository, org.mockito.Mockito.times(3)).save(any());
    }

    @Test
    @DisplayName("생성된 강좌 엔티티는 instructorId와 title을 올바르게 갖는다")
    void createCourse_entityMatchesRequest() {
        // given
        InstructorEntity instructor = InstructorEntity.builder()
                .instructorId("inst_003")
                .email("teacher3@example.com")
                .instructorName("박강사")
                .businessNo("333-44-55555")
                .taxType("GENERAL")
                .onboardingStatus("COMPLETED")
                .bankCredential("{}")
                .termsProfile("{}")
                .instructorProfiles("[]")
                .build();
        given(instructorRepository.findById("inst_003")).willReturn(Optional.of(instructor));
        ArgumentCaptor<CourseEntity> captor = ArgumentCaptor.forClass(CourseEntity.class);
        given(courseRepository.save(captor.capture())).willAnswer(inv -> inv.getArgument(0));

        CreateCourseRequest request = buildCourseRequest("inst_003", "디자인 패턴", 25, 129000);

        // when
        courseService.createCourse(request);

        // then
        CourseEntity saved = captor.getValue();
        assertThat(saved.getInstructorId()).isEqualTo("inst_003");
        assertThat(saved.getTitle()).isEqualTo("디자인 패턴");
        assertThat(saved.getStatus()).isEqualTo("PUBLISHED");
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    private CreateCourseRequest buildCourseRequest(String instructorId, String title, int capacity, int price) {
        return buildCourseRequestWithSessions(instructorId, title, capacity, price, 0);
    }

    private CreateCourseRequest buildCourseRequestWithSessions(String instructorId, String title,
                                                                int capacity, int price, int sessionCount) {
        try {
            CreateCourseRequest req = new CreateCourseRequest();
            setField(req, "instructorId", instructorId);
            setField(req, "title", title);
            setField(req, "capacity", capacity);
            setField(req, "price", price);

            if (sessionCount > 0) {
                List<CreateCourseRequest.CourseSessionInput> sessions = new java.util.ArrayList<>();
                for (int i = 1; i <= sessionCount; i++) {
                    CreateCourseRequest.CourseSessionInput session = new CreateCourseRequest.CourseSessionInput();
                    setField(session, "sessionNo", i);
                    setField(session, "startsAt", java.time.OffsetDateTime.now().plusDays(i));
                    setField(session, "endsAt", java.time.OffsetDateTime.now().plusDays(i).plusHours(2));
                    setField(session, "topic", "회차 " + i);
                    sessions.add(session);
                }
                setField(req, "sessions", sessions);
            }
            return req;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void setField(Object obj, String fieldName, Object value) throws Exception {
        java.lang.reflect.Field field = findField(obj.getClass(), fieldName);
        field.setAccessible(true);
        field.set(obj, value);
    }

    private java.lang.reflect.Field findField(Class<?> clazz, String name) throws NoSuchFieldException {
        try {
            return clazz.getDeclaredField(name);
        } catch (NoSuchFieldException e) {
            if (clazz.getSuperclass() != null) return findField(clazz.getSuperclass(), name);
            throw e;
        }
    }
}
