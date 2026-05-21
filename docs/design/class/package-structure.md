# 패키지 구조도

## 1. 기준

- `groupId`: `com.unicorn.edumng`
- Java package root: `com.unicorn.edumng`
- 서비스 디렉토리명: 배포·문서 기준 `enroll-svc`, `edumng-svc`, `ai-svc` 유지
- Java 패키지 segment: 하이픈 제거 후 `enrollsvc`, `edumngsvc` 사용
- Python 패키지: `ai_svc` 사용

## 2. 공통 모듈

```text
common/src/main/java/com/unicorn/edumng/common/
├── dto/
│   ├── ApiResponse.java
│   ├── PageResponse.java
│   ├── ErrorResponse.java
│   └── EventEnvelope.java
├── domain/
│   ├── Identifiable.java
│   ├── Auditable.java
│   ├── Versionable.java
│   └── BaseDomainEvent.java
├── entity/
│   ├── BaseTimeEntity.java
│   └── BaseVersionEntity.java
├── event/
│   ├── DomainEventPublisher.java
│   ├── IdempotencyChecker.java
│   ├── OutboxMessage.java
│   └── InboxMessage.java
├── cache/
│   ├── CacheManager.java
│   └── CacheKeyBuilder.java
├── exception/
│   ├── ErrorCode.java
│   ├── BusinessException.java
│   └── InfraException.java
└── security/
    ├── UserPrincipal.java
    └── CorrelationIdHolder.java
```

## 3. enroll-svc

```text
enroll-svc/src/main/java/com/unicorn/edumng/enrollsvc/
├── biz/
│   ├── usecase/
│   │   ├── in/
│   │   │   ├── SubmitEnrollmentUseCase.java
│   │   │   ├── GetEnrollmentSummaryUseCase.java
│   │   │   ├── ReceiveTransactionWebhookUseCase.java
│   │   │   ├── ListPaymentMatchesUseCase.java
│   │   │   ├── ConfirmPaymentMatchUseCase.java
│   │   │   ├── RequestRefundUseCase.java
│   │   │   ├── CancelEnrollmentForCompensationUseCase.java
│   │   │   └── GetStudentProfileUseCase.java
│   │   └── out/
│   │       ├── EnrollmentReader.java
│   │       ├── EnrollmentWriter.java
│   │       ├── PaymentMatchReader.java
│   │       ├── PaymentMatchWriter.java
│   │       ├── TransactionInboxWriter.java
│   │       ├── RefundWriter.java
│   │       ├── StudentProfileReader.java
│   │       ├── AiReasonGateway.java
│   │       └── EventPublisherGateway.java
│   ├── service/
│   │   ├── EnrollmentApplicationService.java
│   │   ├── PaymentApplicationService.java
│   │   ├── RefundApplicationService.java
│   │   └── StudentApplicationService.java
│   ├── domain/
│   │   ├── Enrollment.java
│   │   ├── PaymentMatch.java
│   │   ├── TransactionInbox.java
│   │   ├── Refund.java
│   │   ├── StudentProfile.java
│   │   ├── EnrollmentSummary.java
│   │   ├── MatchReason.java
│   │   ├── SeatLockPolicy.java
│   │   ├── PaymentMatchPolicy.java
│   │   └── RefundPolicy.java
│   └── dto/
│       ├── request/
│       │   ├── SubmitEnrollmentRequest.java
│       │   ├── TransactionWebhookRequest.java
│       │   ├── ConfirmPaymentRequest.java
│       │   ├── RefundRequest.java
│       │   └── CompensateEnrollmentRequest.java
│       └── response/
│           ├── SubmitEnrollmentResponse.java
│           ├── EnrollmentSummaryResponse.java
│           ├── WebhookAcceptedResponse.java
│           ├── PaymentMatchListResponse.java
│           ├── ConfirmPaymentResponse.java
│           ├── RefundResponse.java
│           ├── CompensateEnrollmentResponse.java
│           └── StudentProfileResponse.java
└── infra/
    ├── EnrollSvcApplication.java
    ├── controller/
    │   ├── EnrollmentController.java
    │   ├── PaymentController.java
    │   ├── RefundController.java
    │   └── TransactionWebhookController.java
    ├── config/
    │   ├── SecurityConfig.java
    │   ├── SwaggerConfig.java
    │   └── jwt/
    └── gateway/
        ├── entity/
        ├── repository/
        ├── EnrollmentGateway.java
        ├── PaymentMatchGateway.java
        ├── TransactionInboxGateway.java
        ├── RefundGateway.java
        ├── StudentProfileGateway.java
        ├── AiSvcClient.java
        └── EventBackboneGateway.java
```

## 4. edumng-svc

```text
edumng-svc/src/main/java/com/unicorn/edumng/edumngsvc/
├── EdumngSvcApplication.java
├── config/
│   ├── SecurityConfig.java
│   ├── SwaggerConfig.java
│   └── jwt/
├── controller/
│   ├── InstructorOnboardingController.java
│   ├── CourseController.java
│   ├── LiveMeetingController.java
│   ├── ZoomAttendanceWebhookController.java
│   ├── CompletionController.java
│   ├── SubscriptionController.java
│   ├── SubscriptionPaymentController.java
│   ├── NotificationController.java
│   ├── CockpitController.java
│   ├── CockpitEventController.java
│   └── SagaController.java
├── dto/
│   ├── request/
│   │   ├── InstructorOnboardingRequest.java
│   │   ├── CreateCourseRequest.java
│   │   ├── CreateZoomMeetingsRequest.java
│   │   ├── ZoomAttendanceWebhookRequest.java
│   │   ├── CompletionCalculationRequest.java
│   │   ├── SubscriptionUsageCheckRequest.java
│   │   ├── CreateSubscriptionPaymentRequest.java
│   │   ├── NotificationRequestDto.java
│   │   └── RetrySagaRequest.java
│   └── response/
│       ├── InstructorOnboardingResponse.java
│       ├── CreateCourseResponse.java
│       ├── CreateZoomMeetingsResponse.java
│       ├── WebhookAcceptedResponse.java
│       ├── CompletionCalculationResponse.java
│       ├── SubscriptionUsageCheckResponse.java
│       ├── CreateSubscriptionPaymentResponse.java
│       ├── NotificationResponse.java
│       ├── CockpitSummaryResponse.java
│       ├── SagaStatusResponse.java
│       └── RetrySagaResponse.java
├── service/
│   ├── OnboardingService.java
│   ├── OnboardingServiceImpl.java
│   ├── CourseService.java
│   ├── CourseServiceImpl.java
│   ├── LiveMeetingService.java
│   ├── LiveMeetingServiceImpl.java
│   ├── AttendanceService.java
│   ├── AttendanceServiceImpl.java
│   ├── CompletionService.java
│   ├── CompletionServiceImpl.java
│   ├── SubscriptionService.java
│   ├── SubscriptionServiceImpl.java
│   ├── NotificationService.java
│   ├── NotificationServiceImpl.java
│   ├── CockpitService.java
│   ├── CockpitServiceImpl.java
│   ├── SagaService.java
│   ├── SagaServiceImpl.java
│   └── CacheService.java
├── domain/
│   ├── Instructor.java
│   ├── TermsProfile.java
│   ├── TermsSnapshot.java
│   ├── Course.java
│   ├── CourseSession.java
│   ├── LiveMeeting.java
│   ├── AttendanceRecord.java
│   ├── CompletionResult.java
│   ├── Subscription.java
│   ├── NotificationRequestDomain.java
│   ├── CockpitCard.java
│   ├── SagaInstance.java
│   └── SagaStep.java
├── repository/
│   ├── entity/
│   │   ├── InstructorEntity.java
│   │   ├── CourseEntity.java
│   │   ├── CourseSessionEntity.java
│   │   ├── LiveMeetingEntity.java
│   │   ├── AttendanceRecordEntity.java
│   │   ├── CompletionResultEntity.java
│   │   ├── SubscriptionEntity.java
│   │   ├── NotificationRequestEntity.java
│   │   └── SagaInstanceEntity.java
│   └── jpa/
│       ├── InstructorRepository.java
│       ├── CourseRepository.java
│       ├── LiveMeetingRepository.java
│       ├── AttendanceRepository.java
│       ├── CompletionRepository.java
│       ├── SubscriptionRepository.java
│       ├── NotificationRepository.java
│       └── SagaRepository.java
└── client/
    ├── AiSvcClient.java
    ├── EnrollSvcClient.java
    ├── ZoomClient.java
    ├── DiscordClient.java
    ├── PgClient.java
    ├── NotificationChannelClient.java
    ├── CertificateQueueClient.java
    ├── SecretStoreClient.java
    └── EventPublisher.java
```

## 5. ai-svc

```text
ai-svc/
├── app/
│   ├── main.py
│   └── ai_svc/
│       ├── routers/
│       │   ├── match_inference_router.py
│       │   ├── course_page_router.py
│       │   ├── curriculum_parser_router.py
│       │   ├── inference_feedback_router.py
│       │   └── ai_usage_router.py
│       ├── services/
│       │   ├── match_inference_service.py
│       │   ├── course_page_service.py
│       │   ├── curriculum_parser_service.py
│       │   ├── feedback_service.py
│       │   └── usage_service.py
│       ├── prompts/
│       │   ├── prompt_builder.py
│       │   ├── match_reason_prompt_builder.py
│       │   └── course_page_prompt_builder.py
│       ├── parsers/
│       │   ├── response_parser.py
│       │   ├── match_reason_parser.py
│       │   ├── course_page_parser.py
│       │   └── curriculum_excel_parser.py
│       ├── clients/
│       │   ├── llm_client.py
│       │   ├── provider_registry.py
│       │   ├── llm_provider.py
│       │   └── event_publisher.py
│       ├── repositories/
│       │   ├── prompt_repository.py
│       │   ├── feedback_repository.py
│       │   └── usage_repository.py
│       ├── cache/
│       │   ├── cache_manager.py
│       │   ├── usage_limiter.py
│       │   └── circuit_breaker.py
│       └── models/
│           ├── match_models.py
│           ├── course_page_models.py
│           ├── curriculum_models.py
│           ├── feedback_models.py
│           ├── usage_models.py
│           └── metadata_models.py
└── tests/
    └── ai_svc/
```
