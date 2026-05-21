# 아키텍처 패턴 리뷰 의견

## 리뷰 의견 (피오)

### 조건부 승인

### 긍정적 평가
- C1 입금 매칭, C2 이벤트 체인, C3 콕핏 1뷰와 패턴 조합의 연결이 명확함
- 3개 서비스 경계가 유저스토리 v2.2와 일치하여 MVP 운영 복잡도를 낮춤
- Event Sourcing, CQRS, Materialized View를 MVP에서 보류한 판단이 비용 효율 관점에 맞음

### 개선 필요 사항
- [중간] 선정 패턴이 11개로 보여 MVP 범위가 커 보임: 핵심·지원 패턴 구분 필요
- [중간] AI 서비스 책임에 STT·후기 분류가 포함됨: Phase 1.5 후보와 구분 필요
- [낮음] AWS 기준 이벤트 백본 명칭이 추상적임: 다음 단계의 AWS 후보 연결 필요

### 질문 사항
- 콕핏 1뷰의 1.5초 목표를 위한 최소 캐시 대상을 논리 아키텍처에서 확인 필요

## 리뷰 의견 (데브-백)

### 조건부 승인

### 긍정적 평가
- Retry, Circuit Breaker, Queue-Based Load Leveling 조합이 외부 API 장애에 현실적으로 대응함
- Saga를 환불·확정·수료 후속 흐름에 한정하여 적용한 점이 구현 부담을 낮춤
- AI 동기 경로를 룰 기반 폴백으로 보호한 결정이 500ms 목표와 잘 맞음

### 개선 필요 사항
- [높음] NFR-MSG-010의 Kafka, Schema Registry, Outbox, DLQ 표준 반영 부족
- [중간] 알림·Saga가 edumng-svc 내부 모듈임을 구현 기준으로 더 분명히 써야 함
- [중간] Pub/Sub만으로는 DB 저장과 이벤트 발행의 원자성이 보장되지 않음: Outbox 명시 필요
- [낮음] Anti-Corruption Layer 약어 `ACL`은 접근제어 의미와 혼동 가능함: 전체 명칭 병기 권장

### 질문 사항
- 이벤트 브로커를 AWS MSK로 확정할지, EventBridge 대안을 함께 비교할지 결정 필요

## 종합 판단

심각도 높음 1건, 중간 5건, 낮음 2건 확인됨.  
높음 항목은 `pattern-definition.md`에 이벤트 백본 구현 표준을 추가하여 반영함.

## 반영 항목

- AI 서비스 책임을 MVP 필수와 Phase 1.5 후보로 분리
- 선정 패턴을 핵심 패턴과 지원 패턴으로 구분
- NFR-MSG-010 기준으로 Managed Kafka, Schema Registry, Transactional Outbox, DLQ 명시
- `ACL` 약어 대신 `Anti-Corruption Layer` 전체 명칭 사용
- edumng-svc의 알림·Saga 책임이 내부 모듈임을 명시
