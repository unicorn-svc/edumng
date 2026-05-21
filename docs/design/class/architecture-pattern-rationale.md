# 설계 아키텍처 패턴 선택 근거

## 1. 결정 요약

| 서비스 | 선택 패턴 | 근거 |
|--------|-----------|------|
| enroll-svc | Clean Architecture | 입금 매칭, 환불, Saga 보상, 멱등성 검증 등 핵심 도메인 규칙 보호 필요 |
| edumng-svc | Layered Architecture | MVP 통합 운영 서비스로 화면/API 흐름 중심의 빠른 구현과 단순 운영 우선 |
| ai-svc | Python/FastAPI 구조 | Java 서비스가 아니며 FastAPI Router, Pydantic, LLM Client 중심 구조 적용 |

## 2. 패키지·그룹명 기준

- Maven/Gradle `groupId`: `com.unicorn.edumng`
- 공통 Java 패키지: `com.unicorn.edumng.common`
- `enroll-svc` Java 패키지: `com.unicorn.edumng.enrollsvc`
- `edumng-svc` Java 패키지: `com.unicorn.edumng.edumngsvc`
- `ai-svc` Python 패키지: `ai_svc`

## 3. 서비스별 판단

### 3.1 enroll-svc

`enroll-svc`는 신청, 정원 락, 입금 매칭, 1클릭 확정, 환불, 증빙, 수강생 CRM을 소유함.  
외부 거래내역 Gateway, AI 근거 생성, 이벤트 발행, 환불 Saga 보상 등 변경 가능성이 높은 연동도 포함함.  
도메인 규칙이 프레임워크와 외부 API에 끌려가지 않도록 UseCase, Domain, Gateway 경계를 분리함.  

### 3.2 edumng-svc

`edumng-svc`는 온보딩, 강좌, 라이브, 출결, 수료, 구독, 알림, 콕핏, Saga를 통합 운영함.  
MVP에서는 기능 폭이 넓지만 각 기능의 도메인 깊이는 `enroll-svc`보다 얕음.  
Controller, Service, Repository의 표준 Layered 구조로 구현 속도와 운영 단순성을 우선함.  

### 3.3 ai-svc

`ai-svc`는 Python/FastAPI 서비스임.  
FastAPI Router, Pydantic 모델, PromptBuilder, LLMClient, ResponseParser, CacheManager 중심으로 설계함.  
LLM 장애·지연은 캐시와 룰 기반 폴백으로 흡수하고, 응답 메타데이터를 모든 핵심 응답에 포함함.
