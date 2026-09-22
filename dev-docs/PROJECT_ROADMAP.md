# Development Roadmap

## 0. 이 문서의 목적

이 문서는 만들 프로젝트의 목록이 아니다.

이 로드맵의 핵심 원칙은 다음과 같다.

> **프로젝트 개수를 늘리는 것이 아니라, 이전 프로젝트에서 발생한 문제와 학습을 기반으로 다음 프로젝트로 확장한다.**

따라서 각 프로젝트는 독립적인 기술 실습이 아니라, 앞 프로젝트에서 실제로 겪은 한계를 해결하기 위한 다음 단계다.

또한 Claude Code가 이 문서를 장기적인 개발 방향으로 참고하므로, 각 프로젝트는 다음 다섯 가지가 항상 드러나도록 기술한다.

```text
목표          이 프로젝트가 끝났을 때 무엇을 할 수 있어야 하는가
범위          무엇을 하고, 무엇을 하지 않는가
학습 이유     왜 지금 이 기술이 필요한가 (앞 프로젝트의 어떤 문제 때문인가)
검증 방법     무엇으로 "됐다"를 증명하는가
다음 연결     이 프로젝트가 다음 프로젝트의 어떤 문제를 만들어내는가
```

기술 이름만 나열된 항목은 이 문서에서 미완성으로 간주한다.

### 이 문서가 다루지 않는 것

현재 진행 상태는 이 문서에서 관리하지 않는다. 별도 문서인 `CURRENT_PHASE.md`가 담당한다.

```text
PROJECT_ROADMAP.md
  무엇을 만들 것인가
  왜 이 순서로 진행하는가
  각 프로젝트에서 무엇을 학습하는가
  각 프로젝트의 범위는 어디까지인가
  프로젝트 간 문제와 학습은 어떻게 연결되는가
  어떤 원칙으로 기술을 선택하는가
  어떤 원칙으로 Claude Code를 사용하는가

CURRENT_PHASE.md
  현재 어디까지 왔는가
  무엇을 완료했는가
  지금 무엇을 해야 하는가
  다음 작업은 무엇인가
```

이 문서는 특정 시점의 진행 상황과 무관하게 유효해야 한다. 어떤 Phase가 이미 완료되었는지 여부는 이 문서를 읽어서 알 수 없으며, 알 필요도 없다.

Phase가 진행되면 `CURRENT_PHASE.md`만 갱신한다. 이 문서는 **로드맵의 순서나 범위 자체를 바꿔야 할 때만** 수정하며, 그 판단은 §2 "순서는 절대적이지 않다"를 따른다.

### 이 문서들이 사는 곳

두 문서는 각 프로젝트 저장소의 **`dev-docs/` 안**에 두고 코드와 함께 버전 관리한다.

```text
<project>/
  ├── CLAUDE.md          Claude Code 작업 규칙 (저장소 루트)
  └── dev-docs/
      ├── PROJECT_ROADMAP.md
      └── CURRENT_PHASE.md
```

저장소 안에 두는 이유:

- 로드맵과 진행 상태가 코드와 **같은 커밋 이력**을 갖는다. "이 커밋 시점에 어느 Phase였는가"를 기억이 아니라 이력으로 답할 수 있다
- 저장소 밖에 두면 백업·이전·공유가 코드와 분리되고, 사본이 여러 곳에 생겨 어느 것이 최신인지 모호해진다. 진행 상태의 Source of Truth를 자처하는 문서가 여러 벌 존재하는 것은 그 자체로 모순이다
- 절대 경로가 아니라 저장소 상대 경로로 참조되므로 기기나 작업 위치가 바뀌어도 그대로 동작한다

**저장소 밖에 사본을 두지 않는다.** 옮겼다면 원래 위치의 파일은 지운다.

### 다음 프로젝트를 시작할 때

```text
PROJECT_ROADMAP.md   복사해서 가져간다   전체 계획은 프로젝트를 관통한다
CURRENT_PHASE.md     새로 만든다        진행 상태는 프로젝트마다 다르다
```

1. `PROJECT_ROADMAP.md`를 새 저장소의 `dev-docs/`로 복사한다. 이 문서는 프로젝트 하나가 아니라 §1의 전체 여정을 담고 있으므로 프로젝트마다 다시 쓰지 않는다.
2. `CURRENT_PHASE.md`는 **새로 만든다.** 이전 프로젝트의 진행 상태를 들고 가지 않는다. 새 문서의 출발점은 §2가 요구하는 "이전 프로젝트에서 실제로 발생한 문제"다.
3. 이전 프로젝트의 `CURRENT_PHASE.md`는 **그 저장소에 그대로 남긴다.** 거기에 다음 프로젝트가 필요해진 근거(측정값, 장애 사례, 내린 결정과 그 이유)가 들어 있다. 지우면 §2의 연결 관계를 증명할 수 없게 된다.
4. 새 저장소의 `CLAUDE.md`가 `dev-docs/`를 가리키는지 확인한다.

## 1. 전체 로드맵 방향

일반적인 웹 서비스 개발 → 분산 시스템 → 이벤트 기반 시스템 → 백그라운드 처리 → 트래픽/보안 → 운영/관측 순서로 개발 역량을 확장한다.

```text
Jira Lite (핵심 Backend 범위)
  ↓
일반적인 웹 서비스 설계 / CI/CD (Jenkins / Kubernetes / Argo CD)
  ↓
Feature Flag Platform
  ↓
분산 환경 / 캐시 / 실시간 설정 / 동시성
  ↓
Webhook
  ↓
이벤트 기반 / 비동기 / Message Queue / Retry
  ↓
Job Scheduler
  ↓
Background Job / Worker / Distributed Lock / Failure Recovery
  ↓
API Gateway
  ↓
Traffic / Security / Rate Limiting / Timeout / Circuit Breaker
  ↓
Kubernetes 확장
  ↓
다중 서비스 오케스트레이션 / 스케일링
  ↓
Observability
  ↓
Logs / Metrics / Tracing / Alerting / 운영
  ↓
Jira Lite 마무리
  ↓
배운 것을 처음 만든 서비스에 적용하여 완성
```

Jira Lite는 핵심 Backend 범위까지만 먼저 끝내고 다음 프로젝트로 넘어간다. Kanban / Dashboard / UX / Tag / Checklist / Activity는 전체 프로젝트를 완료한 뒤 마지막에 마무리한다. (§3.1, §4)

최종 목표는 다음과 같다.

> 기능을 구현하는 개발자에서, 서비스를 설계하고 부하를 견디게 만들며 장애를 관측하고 원인을 추적하고 복구할 수 있는 개발자로 성장한다.

## 2. 프로젝트 간 연결 관계

각 프로젝트는 다음 프로젝트에서 이전 프로젝트의 결과물을 기반으로 확장할 수 있어야 한다.

새 프로젝트를 시작하는 조건은 "새 기술을 써보고 싶어서"가 아니라 **앞 프로젝트에서 해결되지 않은 문제가 실제로 발생했기 때문**이다.

```text
이전 프로젝트에서 실제 문제가 발생
        ↓
문제의 원인 분석
        ↓
다음 프로젝트의 필요성 발생
        ↓
새로운 기술 / 아키텍처 학습
```

```text
Jira Lite (핵심 Backend 범위)
  ↓  단일 인스턴스로는 설정/상태 공유가 안 된다
Feature Flag Platform
  ↓  설정 변경을 동기 호출로 전파하니 느리고 실패가 전파된다
Webhook
  ↓  즉시 처리할 수 없는 작업과 주기적 실행이 필요하다
Job Scheduler
  ↓  서비스가 여러 개가 되어 공통 진입점과 트래픽 제어가 필요하다
API Gateway
  ↓  서비스와 인스턴스가 늘어나 단일 서비스 기준 클러스터 구성으로는 롤아웃 / 스케일링 / 라우팅을 감당할 수 없다
Kubernetes 확장
  ↓  전체 시스템에서 무슨 일이 일어나는지 알 수 없다
Observability
  ↓  이제 같은 기능을 다르게 설계할 수 있다
Jira Lite 마무리 (Kanban / Dashboard / UX / Tag / Checklist / Activity)
```

각 프로젝트 문서에는 반드시 "왜 다음 기술이 필요한가?"에 대한 답을 앞 프로젝트의 실제 측정값이나 장애 사례로 남긴다.

### 순서는 절대적이지 않다

위 순서는 기본 진행 방향이지 고정된 규칙이 아니다.

**실제 검증 결과에 따라 다음 단계의 범위나 순서를 조정할 수 있다.**

조정이 정당한 경우:

- 부하 테스트 / 장애 테스트 결과, 예상했던 문제가 실제로는 발생하지 않은 경우
- 반대로 다음 단계에서 다루려던 문제가 이미 현재 단계에서 발생한 경우
- 앞 단계의 검증이 끝나지 않아 다음 단계로 넘어가면 원인 분리가 불가능한 경우
- 사용자가 학습 목적으로 명시적으로 결정한 경우

조정할 때는 반드시 다음을 문서로 남긴다.

```text
무엇을 바꿨는가      (순서 변경 / 범위 축소 / 범위 확대)
왜 바꿨는가          (근거가 된 측정값 또는 장애 사례)
바꾸지 않았다면      (원래 순서를 유지했을 때 예상되는 문제)
이후 계획에 미친 영향
```

### 조정 기록

**2026-09-22 — Kubernetes / Argo CD 를 Jira Lite Phase 5 로 당기고, CI 도구를 Jenkins 로 교체 (사용자 결정)**

```text
무엇을 바꿨는가   CI 도구: GitLab CI/CD → Jenkins (전 구간)
                  CD: Jira Lite Phase 5 부터 Argo CD (GitOps) → Kubernetes
                  Kubernetes 도입 시점: API Gateway 이후(§3.6) → Jira Lite Phase 5
                  §3.6 은 "도입" 이 아니라 "다중 서비스 확장" 단계로 바뀜
                  §2 의 "해보고 싶어서는 조정 사유가 되지 않는다" 규칙을 삭제
왜 바꿨는가       써보고 싶어서 (사용자 결정)
바꾸지 않았다면   Phase 5 는 GitLab CI/CD → Docker Compose 배포로 끝나고,
                  Kubernetes / Argo CD 는 서비스가 여러 개가 된 뒤(API Gateway 이후) 처음 다뤘을 것
이후 계획에 미친 영향
                  - Phase 5 범위가 커진다 (클러스터 / manifest / GitOps 가 추가)
                  - Helm / Kustomize 선택, 로컬 클러스터 종류, 이미지 레지스트리가 Phase 5 의 결정 사항이 된다
                  - Feature Flag ~ API Gateway 프로젝트도 Jenkins → Argo CD → Kubernetes 파이프라인 위에서 배포한다
                  - §3.6 은 Ingress 다중 라우팅 / Resource Limit / HPA / 여러 Application 관리 등 확장에 집중한다
```

**2026-09-22 — Phase 3 에 Project 멤버십을 추가 (범위 확대, 사용자 결정)**

```text
무엇을 바꿨는가   Phase 3 필터의 Assignee 를 구현하기 위해 Project 멤버십(project_members)과 tasks.assignee_id 를 도입
                  접근 규칙: 읽기 = ADMIN / 소유자 / 멤버, 관리(수정·삭제·멤버 관리) = ADMIN / 소유자
왜 바꿨는가       Phase 2-A 구조(소유자만 접근)에서는 담당자가 될 수 있는 사람이 소유자 본인뿐이라 Assignee 필터가 의미가 없다
바꾸지 않았다면   Assignee 를 제외하거나, 항상 소유자 본인인 형식적 컬럼만 두었을 것
이후 계획에 미친 영향
                  - Phase 4 Integration Test 대상에 멤버 권한(읽기 가능 / 관리 불가 403 / 제거 시 담당 해제)이 추가된다
                  - 역할 세분화(멤버별 권한, 초대 수락 흐름 등)는 이번 범위에 넣지 않았다
```

## 3. 프로젝트별 상세

### 3.1 Jira Lite (핵심 Backend 범위)

**1차 목표**

> **일반적인 웹 서비스 Backend를 설계하고 구현하는 능력을 확보한다.**

Jira Lite를 "완벽한 서비스"로 만드는 것은 현재 목표가 아니다. 기능의 완성도가 아니라 **설계와 구현 능력**이 이 프로젝트의 산출물이다.

따라서 Jira Lite는 두 단계로 나눠서 진행한다.

```text
Part A (지금)
  핵심 Backend 범위를 완료한 뒤 곧바로 다음 프로젝트로 넘어간다.

Part B (전체 프로젝트 완료 후)
  Kanban / Dashboard / UX / Tag / Checklist / Activity를 마지막에 마무리한다.
```

**Part A — 반드시 먼저 완료할 핵심 범위**

- Backend 기반
- DTO / Validation / Exception Handling
- API Response 설계
- Flyway
- Authentication / Authorization
- JWT / Spring Security
- Ownership / Role
- Project / Task 핵심 CRUD
- Search / Filter / Sort
- Pagination
- Structured Logging / Request ID
- Integration Test / Testcontainers
- Docker / Docker Compose
- Jenkins (CI)
- Kubernetes / Argo CD (CD, GitOps)

기반 기술: REST API / Spring Boot / MyBatis / PostgreSQL / Transaction

**Part B — 지금 완성하지 않고 후순위로 미루는 범위**

- Kanban DnD
- Dashboard
- UX 개선
- Tag / Checklist 등 부가 기능
- Activity / 생산성 고도화

이 기능들은 현재 핵심 학습(웹 서비스 Backend 설계)에 필수적이지 않다. 전체 프로젝트를 모두 완료한 뒤 Jira Lite로 돌아와서 마무리한다. 상세 내용은 §4-B에 있다.

**Frontend**

Part A 기간에는 Backend를 검증할 수 있는 최소한의 화면만 유지한다. 화면 완성도는 Part B에서 다룬다.

**하지 않는 것**

- Redis, Message Broker, Distributed Lock, API Gateway 등 이후 Phase의 인프라 선도입
- Kubernetes 확장 범위(HPA, 다중 서비스 Ingress 라우팅 등)의 선도입 — Phase 5에서는 단일 서비스 배포에 필요한 만큼만 구성한다
- JPA와 MyBatis를 같은 코드베이스에서 억지로 병행

**학습 이유**

분산 시스템을 다루기 전에 단일 서비스의 기본기가 필요하다. 인증/인가, 트랜잭션, 마이그레이션, 테스트, 배포 파이프라인이 없는 상태에서 캐시나 큐를 얹으면 문제의 원인을 분리할 수 없다.

**검증 방법**

- Testcontainers 기반 Integration Test로 인증/인가/Ownership/CRUD/검색/Pagination 검증
- 401 / 403 / Ownership 위반 / ADMIN 접근을 각각 테스트로 고정
- Docker Compose로 전체 환경이 한 번에 뜨는지 확인
- Jenkins Pipeline에서 Build → Test → Image Push → Manifest 갱신까지 통과하고, Argo CD Sync 후 Smoke Test 통과
- 하나의 요청을 Request ID로 로그에서 추적할 수 있는지 확인

**Part A 완료 기준**

위 검증 항목이 통과하면 Kanban / Dashboard / UX가 미완성이어도 Part A는 완료로 본다. 완료 판단 기준은 화면의 완성도가 아니라 위 검증 항목이다. 반대로 위 항목이 끝나지 않은 상태에서는 다음 프로젝트로 넘어가지 않는다.

**다음 연결**

애플리케이션을 여러 인스턴스로 띄우는 순간 설정과 상태가 인스턴스마다 달라진다. 이 문제가 Feature Flag Platform의 출발점이 된다.

### 3.2 Feature Flag Platform

**목표**

> 여러 서버가 존재하는 환경에서 공유되는 설정과 상태를 안정적으로 관리할 수 있다.

**범위**

- Redis / Cache / Cache Invalidation
- Multi-instance / Consistency / Concurrency
- SSE 또는 WebSocket을 통한 실시간 설정 반영
- User-based Rollout / Percentage Rollout
- Audit Log

```text
Admin
  ↓
Feature Flag 변경
  ↓
Redis
  ↓
Multi-instance Application
  ↓
실시간 설정 반영
```

**하지 않는 것**

단순 Redis CRUD 프로젝트로 만들지 않는다. 반드시 다음 문제를 정면으로 다룬다.

- Cache Invalidation
- Stale Data
- 동시성 / 경쟁 조건
- Multi-instance consistency
- 실시간 변경 전파
- Redis 장애 시 애플리케이션 동작

**학습 이유**

Jira Lite를 여러 인스턴스로 확장하면 "어느 서버는 새 설정, 어느 서버는 옛 설정" 문제가 실제로 발생한다. 이것이 분산 환경의 첫 번째 문제다.

**검증 방법**

- 인스턴스 3개 이상을 띄우고 설정 변경 후 전파 지연을 측정
- 동시 변경 시 최종 상태가 일관적인지 확인
- Redis Down 상태에서 서비스가 정상적으로 degrade 되는지 확인
- Cache Hit / Miss 메트릭 기록

**다음 연결**

설정 변경을 모든 인스턴스에 동기 호출로 전파하려 하면 느려지고 실패가 전파된다. 비동기 이벤트 전달의 필요성이 Webhook 프로젝트로 이어진다.

### 3.3 Webhook

**목표**

> 이벤트를 비동기로 전달하고, 실패와 중복을 고려한 안정적인 시스템을 만들 수 있다.

**범위**

```text
Producer
   ↓
Message Queue
   ↓
Consumer
   ↓
Worker
```

- Event-driven Architecture
- Producer / Consumer / Async Processing
- Retry / Exponential Backoff / Timeout
- Idempotency / DLQ / Event Replay
- HMAC Signature

**기술 선택 원칙**

Message Broker를 미리 확정하지 않는다. 이 단계에 도달했을 때 실제 요구사항과 Trade-off를 비교한 뒤 Kafka / RabbitMQ 등에서 선택한다.

비교할 기준:

- 처리량과 지연
- 순서 보장 범위
- 재처리 / Event Replay 가능성
- 소비자 그룹과 확장 방식
- Retry / DLQ 구현 방식
- 운영 및 학습 비용

단, 두 Broker를 동시에 깊게 다루지 않는다. **하나를 선택해 깊게 이해하고, 선택 이유와 비교 결과를 ADR에 기록한다.** 선택하지 않은 Broker는 비교 학습 대상으로만 남긴다.

**학습 이유**

동기 호출로는 외부 시스템의 실패가 곧바로 내 서비스의 실패가 된다. 이벤트를 큐로 분리하면 실패를 격리할 수 있지만, 대신 중복·순서·재시도라는 새로운 문제가 생긴다. 이 트레이드오프를 직접 겪는 것이 목적이다.

**검증 방법**

- 수신 측을 의도적으로 실패시키고 Retry / Backoff / DLQ 동작 확인
- 동일 이벤트 중복 전달 시 결과가 한 번만 반영되는지(Idempotency) 확인
- DLQ에 쌓인 이벤트를 Replay 하여 복구되는지 확인
- Queue Lag / Retry Count / DLQ Count 메트릭 기록

**다음 연결**

이벤트 처리 중 "지금 처리할 수 없는 작업", "일정 시각에 실행할 작업"이 생긴다. 이것이 Job Scheduler로 이어진다.

### 3.4 Job Scheduler

**목표**

> 여러 서버와 Worker가 존재하는 환경에서도 백그라운드 작업을 중복 없이 안정적으로 실행할 수 있다.

**핵심 질문**

> 여러 서버와 Worker가 존재하는 환경에서 하나의 Job을 누가 실행할 것인가?

```text
App #1 ─ Scheduler
App #2 ─ Scheduler
App #3 ─ Scheduler
```

세 인스턴스가 동시에 떠 있어도 동일한 Job이 중복 실행되지 않아야 한다.

**범위**

- Scheduler / Cron / Job Queue / Worker
- Distributed Lock
- Job 상태 관리 / Retry / Timeout / Idempotency
- Failure Recovery / Concurrent Execution / Multi-instance

**기술 선택 원칙**

Distributed Lock의 구현 기술을 미리 확정하지 않는다. 이 단계에서 실제 요구사항과 **직접 실행한 중복 실행 테스트 결과**를 근거로 선택한다.

비교할 기준:

- 락 획득 실패 시 동작
- 락 만료(TTL)와 작업 시간 초과의 처리
- 프로세스 강제 종료 시 락 해제
- 중복 실행 발생률 (실측)
- 기존 인프라로 해결 가능한지 여부
- 운영 및 학습 비용

먼저 현재 보유한 인프라(DB, 이미 도입한 저장소 등)로 해결 가능한지 검토하고, 부족한 경우에만 별도 기술을 도입한다. **선택 이유와 측정 결과를 ADR에 기록한다.**

**학습 이유**

단일 인스턴스에서는 `@Scheduled` 하나로 끝나는 문제가, 인스턴스가 늘어나는 순간 중복 실행 문제로 바뀐다. 분산 락과 작업 상태 관리가 필요한 이유를 실제 중복 실행을 재현해서 이해한다.

**검증 방법**

다음 상황을 직접 재현한다.

```text
Worker #1 실행
Worker #2 동시 실행
Worker #1 장애
Job Retry
Worker Recovery
```

- 10,000회 실행에서 중복 실행 0건을 숫자로 기록
- Worker 강제 종료 후 Job이 유실되지 않고 복구되는지 확인
- Job Duration / Success / Failure 메트릭 기록

**다음 연결**

이 시점에 서비스가 여러 개가 된다. 공통 인증, 트래픽 제어, 장애 격리를 어디서 할 것인가라는 질문이 API Gateway로 이어진다.

### 3.5 API Gateway

**목표**

> 서비스 앞단에서 인증, 트래픽, 장애를 통제할 수 있다.

**도입 조건**

API Gateway는 **실제로 여러 서비스가 존재하는 상황에서** 도입한다. 서비스가 하나뿐인 상태에서 Gateway를 위한 Gateway를 만들지 않는다.

```text
                 Client
                   ↓
              API Gateway
              /    |    \
             ↓     ↓     ↓
          Jira   Flag   Webhook
```

**범위**

- Reverse Proxy / Routing / **Upstream Selection**
- Authentication / API Key
- Rate Limiting / Token Bucket / Sliding Window
- Request ID / Logging / Metrics
- Circuit Breaker / Timeout / Service Isolation

**Upstream Selection의 범위**

Gateway가 담당하는 것은 **요청을 어느 Upstream(서비스)으로 보낼 것인가**에 대한 판단이다.

- 경로 / 헤더 / 버전 기준 Upstream 라우팅
- Upstream Health Check와 비정상 Upstream 제외
- Upstream 단위 Timeout / Retry / Circuit Breaker

인스턴스 단위의 트래픽 분산은 Gateway의 책임이 아니다. Kubernetes 단계 이후에는 다음과 같이 역할을 구분한다.

```text
API Gateway
  → 어떤 서비스로 보낼 것인가 (Upstream Selection)
  → 인증 / Rate Limiting / 장애 격리

Kubernetes Service / Ingress
  → 선택된 서비스의 어느 Pod로 보낼 것인가 (인스턴스 단위 트래픽 분산)
```

Gateway가 개별 Pod 목록을 직접 관리하지 않는다. Gateway는 서비스 단위까지만 알고, 그 아래 분산은 Kubernetes Service에 위임한다. Kubernetes는 Jira Lite Phase 5부터 이미 있으므로 이 경계를 처음부터 지킨다.

**학습 이유**

서비스마다 인증과 로깅을 중복 구현하면 일관성이 깨진다. 또한 한 서비스의 장애가 전체로 전파되는 것을 앞 프로젝트들에서 이미 경험했으므로, 그 격리 지점을 만든다.

**검증 방법**

- Rate Limit 초과 시 429가 정확히 동작하는지 부하 테스트로 확인
- 하위 서비스 하나를 죽였을 때 Circuit Breaker가 열리고 다른 서비스가 살아있는지 확인
- Request ID가 Gateway → 서비스 → 로그까지 이어지는지 확인
- Request Rate / Latency / Error Rate 기록

**다음 연결**

서비스가 여러 개, 인스턴스가 여러 개가 되면 단일 서비스 기준으로 구성한 클러스터와 배포 구조로는 롤아웃, 스케일링, 서비스 간 라우팅을 감당할 수 없다. 이것이 Kubernetes 확장의 출발점이다.

### 3.6 Kubernetes 확장

**목표**

> 여러 서비스를 선언적으로 배포하고, 배포 상태를 Git과 일치시킨 채로 스케일링할 수 있다.

**전제**

Kubernetes와 Argo CD는 **Jira Lite Phase 5에서 단일 서비스로 이미 도입했다** (§2 조정 기록 2026-09-22). 이 단계는 처음 배우는 단계가 아니라, **API Gateway 단계에서 서비스가 실제로 여러 개가 된 이후** 기존 클러스터와 GitOps 구조를 다중 서비스로 확장하는 단계다.

```text
Git Repository (manifest)
        ↓
     Argo CD
        ↓ sync
   Kubernetes Cluster
   ┌──────┬──────┬──────┐
   ↓      ↓      ↓      ↓
 Jira   Flag  Webhook  Worker
```

**범위** (Phase 5에서 다룬 기본 요소 위에 추가하는 것)

- 서비스별 Deployment / Service와 Ingress 기반 다중 서비스 라우팅
- Resource Request / Limit
- Horizontal Pod Autoscaler
- 여러 서비스의 Argo CD Application 관리 (서비스별 Sync / Rollback 분리)
- 서비스 간 설정 / Secret 분리
- 부하 상황에서의 Rolling Update

기본 요소(Pod / Deployment / Service, ConfigMap / Secret, Probe, Rolling Update / Rollback, 매니페스트 관리 도구, Argo CD Sync / Self-Heal / Drift)는 Phase 5 범위다.

**CI와 CD의 분리** (Phase 5에서 확립한 구조를 그대로 유지)

```text
Jenkins
  build → test → image push → manifest 업데이트(commit)
        ↓
Git Repository
        ↓
     Argo CD  (감지 후 자동 sync)
        ↓
  Kubernetes Cluster
```

Jenkins가 클러스터에 직접 `kubectl apply` 하지 않는다. 배포 상태는 항상 Git에서 확인할 수 있어야 한다.

**학습 이유**

서비스와 인스턴스가 늘어나면 서비스별 배포 순서, 무중단 롤아웃, 부하에 따른 스케일링, 서비스 간 라우팅을 단일 서비스 구성으로 감당할 수 없다.

**검증 방법**

- Rolling Update 중 요청이 실패하지 않는지 여러 서비스에 부하를 주면서 확인
- HPA가 부하에 따라 Pod 수를 늘리고 줄이는지 확인
- Ingress가 경로별로 올바른 서비스에 요청을 보내는지 확인
- 한 서비스의 Rollback이 다른 서비스 배포에 영향을 주지 않는지 확인

**다음 연결**

배포는 자동화됐지만, 여러 Pod와 서비스에 흩어진 로그와 지표를 사람이 따라갈 수 없게 된다. 이것이 Observability의 출발점이다.

### 3.7 Observability

**목표**

> 서비스를 배포한 이후에도 무슨 일이 일어나고 있는지 파악하고, 장애 원인을 추적할 수 있다.

**범위**

- Structured Logging / Metrics / Distributed Tracing
- OpenTelemetry / Prometheus / Grafana / Loki
- Trace Backend: **Tempo와 Jaeger 중 하나만 실제로 구축한다.** 선택하지 않은 쪽은 비교 학습으로만 다루며, 선택 이유를 ADR에 기록한다.
- Alert / P50 / P95 / P99 / Error Rate / Throughput
- Resource Monitoring / 장애 원인 분석

**학습 이유**

앞선 프로젝트들에서 이미 부하 테스트와 장애 테스트를 해왔지만, 그때마다 원인 추적은 수작업이었다. Kubernetes 위에서 Pod가 수시로 교체되면 수작업 추적은 불가능해진다. 마지막 프로젝트는 그 추적을 시스템으로 만드는 것이다.

**검증 방법**

- 하나의 요청이 Gateway → 서비스 → Queue → Worker까지 하나의 Trace로 연결되는지 확인
- 의도적으로 발생시킨 장애를 대시보드만 보고 원인 지점까지 특정
- Alert이 실제로 발화하고, 오탐이 과도하지 않은지 확인

**다음 연결**

기존 프로젝트들을 모두 연결하여 전체 시스템을 하나의 관측 대상으로 만든다. 여기까지 오면 처음 만든 Jira Lite로 돌아가, 그동안 배운 것을 적용해 마무리한다.

### 3.8 Jira Lite 마무리 (최종 단계)

**목표**

> 지금까지 배운 내용을 처음 만든 서비스에 적용하여 Jira Lite를 완성한다.

**범위**

- Tag / Checklist
- Kanban DnD
- Dashboard
- Activity / 생산성
- UX 개선

**학습 이유**

처음부터 모든 기능을 구현하면 **기능 개발 경험으로 끝난다.**

먼저 여러 프로젝트를 통해 Cache, Consistency, Event, Async Processing, Distributed Execution, Traffic Control, Observability를 학습한 다음 Jira Lite로 돌아와 같은 기능을 다시 설계하면, 이전과 다른 관점으로 시스템을 설계할 수 있다.

따라서 이 단계는 "남은 기능 처리"가 아니라 **전체 학습 내용을 기존 서비스에 적용하는 최종 프로젝트**다. 같은 기능을 다르게 만들 수 있게 되었는지가 이 단계의 진짜 검증 항목이다.

**검증 방법**

- Kanban 순서 변경을 동시에 요청했을 때 데이터가 깨지지 않는지 확인
- Dashboard 집계 쿼리의 부하를 측정하고 개선 전후를 기록
- Activity 기록이 본 요청의 응답 시간에 영향을 주지 않는지 확인
- 화면에서 발생한 오류를 Observability에서 추적할 수 있는지 확인

**주의**

배운 기술을 쓰기 위해 기능을 복잡하게 만들지 않는다. §9 원칙은 이 단계에서도 그대로 적용된다.

상세 Phase는 §4-B에 있다.

## 4. Jira Lite 상세 개발 순서

Jira Lite는 **한 번에 완성하지 않는다.** 핵심 Backend 범위(Part A)를 먼저 끝내고 다음 프로젝트로 넘어간 뒤, 전체 프로젝트를 모두 완료한 다음 Jira Lite로 돌아와 나머지를 마무리한다(Part B).

```text
[Part A] 지금 완료할 핵심 Backend 범위
1. Backend 기반
        ↓
2. 인증 / 인가
        ↓
3. Task 핵심 CRUD / Search / Filter / Sort
        ↓
4. Pagination / Integration Test / Testcontainers / Docker
        ↓
5. CI/CD (Jenkins / Kubernetes / Argo CD)
        ↓
   Feature Flag 프로젝트로 이동

        ⋯ Feature Flag → Webhook → Job Scheduler
          → API Gateway → Kubernetes 확장 → Observability ⋯

[Part B] 전체 프로젝트 완료 후 Jira Lite 마무리
F1. Tag / Checklist
        ↓
F2. Kanban DnD
        ↓
F3. Dashboard
        ↓
F4. Activity / 생산성
        ↓
F5. UX
```

Part A가 끝나면 Jira Lite는 "미완성 서비스"이지만 **학습 목표 관점에서는 완료된 상태**다. 이 시점의 판단 기준은 화면의 완성도가 아니라 §3.1의 검증 방법 통과 여부다.

## 4-A. Part A — 지금 완료할 핵심 Backend 범위

### Phase 1 — Backend 기반

현재 CRUD API를 실무적인 Backend 구조로 개선한다.

**DTO**

Controller가 Domain 객체를 직접 Request/Response로 사용하지 않도록 한다.

```text
Controller
    ↓
Request DTO
    ↓
Service
    ↓
Domain
```

Response DTO도 별도로 관리한다.

**Validation**

- 필수값
- 길이 제한
- 잘못된 상태값
- 잘못된 날짜
- 잘못된 요청
- 기타 입력값 검증

**@RestControllerAdvice**

전역 예외 처리를 구현한다. 처리 대상:

- Validation Exception
- Not Found
- Bad Request
- Unauthorized
- Forbidden
- Conflict
- Internal Server Error

**API 응답 통일**

성공/실패 응답 구조를 일관되게 만든다.

```json
{
  "success": true,
  "data": {},
  "error": null
}
```

```json
{
  "success": false,
  "data": null,
  "error": {
    "code": "PROJECT_NOT_FOUND",
    "message": "Project not found"
  }
}
```

**Structured Logging / Request ID**

§5가 Jira Lite에 요구하는 최소 관측 항목을 이 Phase에서 함께 넣는다. 예외 처리·응답 형식과 같은 층의 작업이고, 뒤에서 소급 적용하면 이미 만들어진 엔드포인트를 전부 고쳐야 하기 때문이다.

- 요청 1건에 Request ID를 부여하고 응답·로그에서 추적 가능하게 한다.
- 로그를 문자열 연결이 아니라 구조화된 형태로 남긴다.

여기서 Observability 스택(OpenTelemetry / Prometheus / Grafana)은 도입하지 않는다. 이 단계에서는 애플리케이션 로그까지만 다룬다.

### Phase 1-A — Persistence 전략

Jira Lite는 우선 **MyBatis 중심으로 구현한다.** 목표는 SQL과 DB 설계를 충분히 이해하는 것이다.

```text
Controller
    ↓
Service
    ↓
MyBatis
    ↓
PostgreSQL
```

JPA/Hibernate를 억지로 같은 프로젝트에서 병행하지 않는다.

다만 프로젝트가 안정화된 이후, 학습 목적으로 특정 조회 기능 등을 JPA/Hibernate로 별도 비교 구현할 수 있다. 이 경우에도 기술을 섞는 것 자체를 목적으로 하지 않는다.

비교할 내용:

- SQL 제어
- Query 복잡도
- Mapping
- N+1
- Fetch 전략
- Pagination
- Transaction
- 성능
- 유지보수성

즉:

> MyBatis vs JPA를 직접 비교해서 어떤 상황에서 어떤 접근이 적합한지 이해한다.

### Phase 1-B — Flyway

기존 `schema.sql` 중심 DB 관리를 Flyway Migration으로 전환한다.

```text
V1__init.sql
V2__add_users.sql
V3__add_project_owner.sql
V4__add_task_tags.sql
```

단순히 Migration 파일을 사용하는 것에서 끝내지 않는다. 학습할 내용:

- Migration Versioning
- Migration History
- Migration 실패와 복구
- Schema 변경 전략
- Backward Compatibility
- 배포 순서
- 기존 Migration 수정 금지 원칙
- 새로운 변경은 새로운 Migration으로 추가

핵심 원칙:

> 이미 적용된 Migration은 역사로 취급하고 함부로 수정하지 않는다.

### Phase 2 — 인증 / 인가

스키마가 아직 작을 때 User와 권한 구조를 먼저 도입한다.

**User**

```text
User
 ├── id         (PK, 내부 식별자)
 ├── loginId    (로그인 식별자, UNIQUE)
 ├── email      (연락용. UNIQUE 아님, NULL 허용)
 ├── password
 ├── name
 ├── role
 └── createdAt
```

로그인 식별자는 `email`이 아니라 별도의 `loginId`다. 변경 이력과 근거는 `CURRENT_PHASE.md`에 있다.

Role:

- USER
- ADMIN

**구현 순서**

```text
회원가입
 ↓
Password Hash
 ↓
로그인
 ↓
Access Token
 ↓
Spring Security
 ↓
JWT 검증
 ↓
Authentication
 ↓
Authorization
```

필요한 경우 Refresh Token을 추가한다.

JWT 자체를 직접 구현하는 것을 목표로 하지 않는다. Spring Security를 사용해 인증과 인가의 흐름을 이해한다.

**검증**

반드시 다음 상황을 테스트한다.

```text
인증되지 않은 요청
 → 401

인증됐지만 권한 없음
 → 403

다른 사용자의 Project 접근
 → Ownership 검사 실패

ADMIN
 → 관리자 기능 접근 가능
```

### Phase 2-A — Ownership

Role 기반 접근 제어만 구현하지 않는다. 다음 구조를 유지한다.

```text
User
 ↓
Project
 ↓
Task
```

Project에 owner를 추가한다. 일반 사용자는 자신의 Project / Task만 접근할 수 있어야 하고, 관리자는 권한 정책에 따라 전체 데이터를 접근할 수 있다.

중요한 것은 다음 구조다.

```text
Authentication
      ↓
Role
      ↓
Ownership
      ↓
Resource Access
```

Spring Security와 `@PreAuthorize` 등을 활용하되, Controller에 권한 검사를 흩뿌리지 않고 서비스/도메인 접근 규칙이 일관되도록 설계한다.

### Phase 3 — Task 핵심 CRUD / Search / Filter / Sort

인증/인가가 적용된 상태에서 Task의 **핵심 조회 기능**까지 완성한다. Tag / Checklist 등 부가 기능은 이 단계에서 다루지 않고 Part B로 미룬다.

**핵심 CRUD**

Project / Task의 기본 CRUD는 초기 구축에서 이미 동작한다. 이 Phase에서 새로 만드는 것이 아니라, **인증/인가가 들어온 뒤에도 같은 규칙(Ownership / Role)이 적용되는지 다시 점검**하는 것이 목적이다.

- Project와 Task의 관계
- 상태(Status) 변경 API
- 기존 CRUD에 Ownership / Role 적용 여부 점검
- Project 멤버십 (Assignee 의 전제, §2 조정 기록 2026-09-22) — 읽기는 멤버까지, 관리는 소유자만

**검색**

- 제목
- 설명

**필터**

- Status
- Priority
- Project
- Assignee
- Due Date
- Created Date

**정렬**

- Created At
- Updated At
- Priority
- Due Date

**중요한 원칙**

모든 신규 API가 처음부터 다음 규칙을 포함해야 한다.

- 일반 사용자 → 자신의 데이터만 접근
- 관리자 → 관리자 권한에 따라 전체 데이터 접근

### Phase 4 — Pagination / Test / Docker

**Pagination**

Project / Task 등의 목록 API에 Pagination을 적용한다. (Activity 목록은 Part B에서 추가한다.)

```text
?page=0&size=20
```

**Integration Test**

단순 Mock 기반 테스트에만 의존하지 않는다. 가능한 경우 Testcontainers를 사용한다.

```text
JUnit
  ↓
Spring Boot
  ↓
Testcontainers
  ├── PostgreSQL
  └── 필요한 경우 Redis
```

핵심 테스트 대상:

- Authentication
- Authorization
- Project Ownership
- Task Ownership
- Admin Permission
- CRUD
- Search
- Filter
- Sort
- Pagination
- Transaction

(Kanban Update, Tag / Checklist 등 Part B 기능의 테스트는 해당 기능을 구현하는 시점에 추가한다.)

**Docker**

로컬에서 전체 환경을 쉽게 실행할 수 있도록 한다.

```text
Frontend
    ↓
Backend
    ↓
PostgreSQL
```

필요하면 Redis 등 이후 기능에 필요한 인프라도 Docker Compose로 관리한다.

### Phase 5 — CI/CD (Jenkins / Kubernetes / Argo CD)

Part A의 마지막 단계로 CI/CD를 추가한다. **CI는 Jenkins, CD는 Argo CD(GitOps)** 이며 배포 대상은 **Kubernetes**다. (§2 조정 기록 2026-09-22)

```text
Developer
    ↓
Git Push / Pull Request
    ↓
Jenkins (Jenkinsfile)
    ↓
build      : Gradle Build
    ↓
test       : Unit Test / Integration Test (Testcontainers)
    ↓
package    : Docker Build
    ↓
registry   : Image Push (레지스트리 미확정)
    ↓
manifest   : 이미지 태그를 manifest 저장소에 commit
    ↓
Git Repository (manifest)
    ↓
Argo CD    : 변경 감지 → Kubernetes 에 sync
    ↓
verify     : Smoke Test
```

**CI와 CD의 분리** — Jenkins는 이미지와 manifest 갱신까지만 한다. **Jenkins가 클러스터에 직접 `kubectl apply` 하지 않는다.** 클러스터 반영은 Argo CD만 하고, 배포 상태는 항상 Git에서 확인할 수 있어야 한다.

**사용 요소**

- Jenkins
  - `Jenkinsfile` 기반 Declarative Pipeline
  - Stage / Agent / Artifact / Cache
  - Credentials를 통한 비밀값 관리
  - Pull Request 병합 전 검증
- Kubernetes (단일 서비스 배포에 필요한 만큼)
  - Pod / Deployment / Service
  - ConfigMap / Secret
  - Liveness / Readiness Probe
  - Rolling Update / Rollback
- 매니페스트 관리: **Helm과 Kustomize 중 하나를 선택해서 구축한다.** 선택하지 않은 쪽은 비교 학습으로만 다루며 선택 이유를 ADR에 기록한다.
- Argo CD
  - Git을 배포의 단일 진실 공급원(Single Source of Truth)으로 사용
  - Sync / Auto Sync / Self-Heal
  - Drift 감지
  - 배포 이력과 Rollback

**이 단계에서 결정할 것 (미확정 — 도달하기 전에 확정하지 않는다)**

- 로컬 클러스터 종류 (kind / minikube / k3s 등)
- 이미지 레지스트리
- Helm / Kustomize
- Jenkins 실행 위치와 Testcontainers를 위한 Docker 실행 방식
- manifest를 애플리케이션 저장소에 둘지 별도 저장소로 둘지

**검증 방법**

- Pull Request에서 Jenkins Pipeline이 build / test를 통과해야 병합할 수 있는지 확인
- main 병합 후 이미지 push → manifest commit → Argo CD sync → Smoke Test까지 사람이 개입하지 않고 이어지는지 확인
- 클러스터에서 수동으로 리소스를 변경한 뒤 Argo CD가 Drift를 감지하고 되돌리는지 확인
- Git revert 만으로 이전 버전 롤백이 되는지 확인
- Pod를 강제로 죽였을 때 자동 복구되는지, Readiness Probe 실패 시 트래픽이 가지 않는지 확인

**주의**

- Testcontainers를 CI에서 실행하려면 Jenkins agent에 Docker 실행 권한이 필요하다. 이 설정 방식과 선택 이유를 ADR에 기록한다.
- 로컬 개발 환경은 계속 **Docker Compose**로 띄운다(Phase 4). Kubernetes는 배포 대상이다.
- HPA, 다중 서비스 Ingress 라우팅, Resource Limit 튜닝 등은 서비스가 여러 개가 된 뒤의 범위다(§3.6). 여기서는 도입하지 않는다.

CI/CD 자체가 이 프로젝트의 핵심 학습 목표는 아니지만, 실제 서비스를 배포 가능한 형태로 만드는 것을 경험한다.

**Part A 완료 시점**

여기까지 끝나면 Jira Lite를 더 진행하지 않고 **Feature Flag Platform으로 넘어간다.** 남은 기능은 Part B에 기록되어 있으므로, 잊지 않기 위해 계속 붙잡고 있을 필요가 없다.

## 4-B. Part B — 전체 프로젝트 완료 후 Jira Lite 마무리

이 단계는 **Feature Flag → Webhook → Job Scheduler → API Gateway → Kubernetes 확장 → Observability를 모두 완료한 이후**에 진행한다.

목적은 단순히 남은 기능을 채우는 것이 아니다.

> 앞선 프로젝트에서 배운 동시성, 캐시, 이벤트, 분산 실행, 트래픽 제어, 관측을 **내가 처음 만든 서비스에 직접 적용해서 마무리한다.**

돌아왔을 때 다음을 함께 적용할 수 있는지 검토한다.

```text
Kanban 순서 변경   → 동시성 / Transaction / 충돌 처리 (Feature Flag·Job Scheduler 학습 적용)
Dashboard 집계     → 캐시 / 쿼리 최적화 / 부하 측정 (Feature Flag·Load Test 학습 적용)
Activity 기록      → 이벤트 기반 비동기 처리 (Webhook 학습 적용)
전체 화면          → Request ID / Metrics / Tracing (Observability 학습 적용)
```

단, 여기서도 §9 원칙은 그대로 적용된다. 배운 기술을 넣기 위해 기능을 복잡하게 만들지 않고, **해당 기능에서 실제로 문제가 발생할 때만** 적용한다.

### Phase F1 — Tag / Checklist

Task의 부가 기능을 추가한다.

**Tag**

```text
Task
 ├── Tag
 ├── Tag
 └── Tag
```

**Checklist**

```text
Task
 ├── Checklist Item
 ├── Checklist Item
 └── Checklist Item
```

### Phase F2 — Kanban DnD

Kanban Board에서 Drag & Drop을 지원한다.

```text
TODO
  ↓
DOING
  ↓
DONE
```

상태 변경뿐 아니라 Column 내부 순서 변경도 지원한다. 필요한 경우 Task에 position 등의 정렬 값을 추가한다.

고려사항:

- 상태 변경
- 순서 변경
- Transaction
- 동시성
- position 재계산
- Optimistic Update
- 실패 시 Rollback

### Phase F3 — Dashboard

**일반 사용자**

- Project 수
  - 진행 중 Project
  - 완료 Project
- 전체 Task
  - TODO
  - DOING
  - DONE
- 완료율
- Project별 진행률
- 기간별 Task 완료량

**관리자**

관리자에게만 표시:

- 전체 사용자 수
- 활성 사용자
- 전체 Project
- 전체 Task
- 사용자 활동
- 시스템 전체 통계

### Phase F4 — 기록 / 생산성

**Activity History**

주요 변경사항을 기록한다. 예:

- User A가 Task를 생성했습니다.
- User A가 Task 상태를 TODO → DOING으로 변경했습니다.
- User A가 Priority를 HIGH로 변경했습니다.

기록 대상:

- 생성
- 수정
- 상태 변경
- Priority 변경
- 담당자 변경
- 삭제

**생산성**

- 최근 작업
- 완료한 Task
- 기간별 완료량
- Project별 생산성
- 사용자별 활동
- Activity Timeline

### Phase F5 — UX

서비스의 실제 사용성을 개선한다.

**Loading**

- Page Loading
- API Loading
- Button Loading
- Skeleton

**Empty State**

데이터가 없을 때 적절한 안내를 제공한다.

**Error State**

- 네트워크 오류
- API 오류
- 권한 오류
- 서버 오류

**Feedback**

- Toast
  - Success Message
  - Error Message
- Confirmation

삭제 등 위험한 작업에 Confirmation Modal을 적용한다.

**기타**

- Responsive UI
- Keyboard Interaction
- Modal
- Dropdown
- 접근성 기본 개선

## 5. Observability는 마지막 프로젝트에서만 시작하지 않는다

Observability 프로젝트는 최종적으로 별도로 진행하지만, 이전 프로젝트부터 조금씩 도입한다. 각 프로젝트에서 최소한 다음은 남긴다.

### Jira Lite

```text
Structured Logging
Request ID
```

### Feature Flag

```text
Metrics
Cache Hit / Miss
```

### Webhook

```text
Queue Metrics
Retry Count
DLQ Count
```

### Job Scheduler

```text
Job Duration
Success / Failure
Worker Metrics
```

### API Gateway

```text
Request Rate
Latency
Error Rate
```

### Kubernetes / Argo CD

```text
Pod Restart Count
Deployment Rollout 상태
Resource Usage (CPU / Memory)
Argo CD Sync 상태 / Drift
```

### 최종 Observability 프로젝트

```text
OpenTelemetry
Prometheus
Grafana
Loki
Tempo 또는 Jaeger
Alerting
Distributed Tracing
```

최종 프로젝트에서는 기존 프로젝트들을 연결하여 전체 시스템을 관측할 수 있도록 한다.

## 6. 검증 방법

기능 구현으로 프로젝트를 끝내지 않는다. 모든 프로젝트는 아래 방식으로 검증한다.

### 6.1 테스트 환경

초기에는 별도의 서버를 구매하지 않는다. Docker를 이용하여 로컬 PC에서 개발/테스트한다.

최종적으로 다음과 같은 환경을 구성할 수 있도록 한다.

```text
                    k6
                     ↓
                API Gateway
                     ↓
          ┌──────────┼──────────┐
          ↓          ↓          ↓
        App #1     App #2     App #3
          │          │          │
          └──────────┼──────────┘
                     ↓
          Redis / Message Broker
                     ↓
                PostgreSQL
                     ↓
                  Workers
                     ↓
              Observability
```

### 6.2 테스트 데이터

필요한 경우 별도의 Test Data Generator를 만든다.

```text
Users          100,000
Projects       300,000
Tasks          5,000,000
Activities     30,000,000
```

실제 서비스와 유사한 데이터 분포를 사용한다. Activity 데이터는 해당 기능이 존재하는 시점(§4-B 이후)부터 포함한다.

### 6.3 사용자 트래픽

실제 사용자를 모집하는 것이 아니라 k6 등의 도구로 Virtual User를 생성한다.

```text
VU 1
VU 2
VU 3
...
VU 1000
```

사용자 행동도 시나리오화한다. 아래 시나리오 중 Kanban / Dashboard 관련 동작은 해당 기능이 존재하는 시점(§4-B 이후)에 포함한다. Part A 기간에는 구현된 API 범위로만 시나리오를 구성한다.

**일반 사용자**

```text
Login
 ↓
Dashboard
 ↓
Project
 ↓
Kanban
 ↓
Task 조회
```

**적극적인 사용자**

```text
Login
 ↓
Task Search
 ↓
Task Create
 ↓
Task Update
 ↓
Kanban Move
```

**관리자**

```text
Login
 ↓
Admin Dashboard
 ↓
User List
 ↓
Statistics
```

### 6.4 Load Test

부하 테스트에서 특정 숫자를 달성하는 것을 목표로 하지 않는다.

다음 패턴을 테스트한다.

**정상 부하**

```text
100 RPS
```

**점진적 증가**

```text
100
 ↓
200
 ↓
500
 ↓
1000 RPS
```

**Spike**

```text
100 RPS
 ↓
2000 RPS
```

목표는 "1000 RPS 성공"이 아니라 **어디서 무너지는지 아는 것**이다. 따라서 다음과 같이 기록한다.

```text
100 RPS
P95: 120ms

500 RPS
P95: 350ms

1000 RPS
P95: 2.8s
```

그리고 다음을 반복한다.

```text
병목
 ↓
원인
 ↓
개선
 ↓
재측정
```

확인할 지표:

- RPS
- P50
- P95
- P99
- Error Rate
- CPU
- Memory
- DB CPU
- DB Connection Pool
- Redis
- Queue Lag

### 6.5 Failure Test

각 프로젝트에서 실제 장애를 의도적으로 발생시킨다.

```text
Redis Down
DB Down
Worker Down
External API Timeout
Network Error
```

확인할 것:

- 정상적으로 실패하는가
- Retry가 동작하는가
- Retry 폭주가 발생하지 않는가
- 장애가 다른 서비스로 전파되는가
- Timeout이 정상적으로 적용되는가
- 복구 후 정상 상태로 돌아오는가
- Observability에서 장애를 확인할 수 있는가

### 6.6 Performance Record

모든 성능 개선은 숫자로 기록한다.

```text
Before

P95: 820ms

Problem

DB Connection Pool 고갈

Solution

- Query 개선
- Index 추가
- Connection Pool 조정

After

P95: 140ms
```

또는:

```text
Before

중복 Job 실행 발생

Solution

Distributed Lock 적용

After

10,000회 실행
중복 실행: 0건
```

단순히:

> Redis를 사용해서 빨라졌다.

처럼 기록하지 않는다. 반드시:

```text
문제
 ↓
원인
 ↓
해결
 ↓
측정
 ↓
결과
```

를 남긴다.

## 7. 문서화

각 프로젝트마다 다음을 유지한다.

- README
- Architecture
- API 설계
- DB 설계
- ADR
- 기술 선택 이유
- 장애 시나리오
- Load Test 결과
- Failure Test 결과
- 성능 개선 결과
- Trade-off
- Test 결과

기술 이름만 나열하지 않는다. 다음과 같이 기록하지 않는다.

- Redis 사용
- Message Broker 사용
- Docker 사용

반드시:

```text
문제
 ↓
왜 이 기술을 선택했는가
 ↓
어떻게 구현했는가
 ↓
어떤 문제가 발생했는가
 ↓
어떻게 개선했는가
 ↓
결과가 어떻게 달라졌는가
```

를 기록한다.

## 8. 공통 개발 원칙

모든 프로젝트에서 단순히 기능을 구현하는 것으로 끝내지 않는다. 항상 다음 순서로 진행한다.

```text
문제 정의
   ↓
설계
   ↓
구현
   ↓
테스트
   ↓
부하 테스트
   ↓
장애 테스트
   ↓
문제 발견
   ↓
개선
   ↓
재측정
   ↓
문서화
```

## 9. 기술을 미리 과도하게 도입하지 않는다

현재 Phase에서 필요하지 않은 기술을 다음 Phase를 위해 미리 구현하지 않는다.

```text
Jira Lite에서
Redis
Message Broker
Gateway
Distributed Lock
```

등을 단순히 미래를 대비한다는 이유로 미리 넣지 않는다. (Kubernetes / Argo CD는 §2 조정 기록에 따라 Jira Lite Phase 5에서 도입한다. 그 전 Phase에서 선행 도입하지 않는다.)

각 기술은 **문제가 발생했을 때 도입한다.**

목표는:

> "기술을 많이 사용한 프로젝트"

가 아니라

> "왜 이 기술이 필요한지 설명할 수 있는 프로젝트"

이다.

## 10. 기술 스택

실무에서 널리 사용되는 기술을 기준으로 정리하되, **도입 시점은 §9 원칙을 따른다.** 아래 표의 "도입 시점"보다 먼저 도입하지 않는다.

### 10.1 Jira Lite에서 사용하는 스택

| 영역 | 기술 | 비고 |
| --- | --- | --- |
| 언어 / 런타임 | Java (LTS) | 현재 사용 중인 버전 유지 |
| 프레임워크 | Spring Boot 3.5.x | MyBatis starter 호환 문제로 4.x로 올리지 않는다. 올리려면 호환 starter가 선행 조건 |
| 빌드 | Gradle | |
| Persistence | MyBatis | 주 사용. JPA는 안정화 이후 비교 구현용 (§Phase 1-A) |
| DB | PostgreSQL | |
| Migration | Flyway | schema.sql 대체 |
| 보안 | Spring Security + JWT | |
| 테스트 | JUnit 5, Testcontainers | Integration Test는 Testcontainers 기준 |
| 컨테이너 | Docker, Docker Compose | 로컬 전체 환경 실행 |
| CI | **Jenkins** | `Jenkinsfile` (Declarative Pipeline). Phase 5 |
| CD (GitOps) | **Argo CD** | Git 상태를 클러스터에 sync. Phase 5 |
| 오케스트레이션 | Kubernetes | 단일 서비스 배포 범위. 로컬 클러스터 종류는 미확정. Phase 5 |
| 매니페스트 관리 | Helm 또는 Kustomize 중 **하나만 구축** | 미확정 — Phase 5에서 선택, ADR 기록 |
| 이미지 레지스트리 | 미확정 | Phase 5에서 선택 |
| 로깅 | Structured Logging + Request ID | Observability 최소 도입 |

### 10.2 이후 단계에서 추가되는 스택

| 도입 시점 | 영역 | 기술 |
| --- | --- | --- |
| Feature Flag | Cache / 분산 상태 | Redis |
| Feature Flag | 실시간 전파 | SSE 또는 WebSocket |
| Webhook | Message Broker | 미확정 — Kafka / RabbitMQ 등을 요구사항·Trade-off 비교 후 선택, ADR 기록 |
| Job Scheduler | 스케줄링 | Spring Scheduler + Cron |
| Job Scheduler | Distributed Lock | 미확정 — 요구사항과 중복 실행 테스트 결과를 근거로 선택, ADR 기록 |
| API Gateway | Gateway | Spring Cloud Gateway (기존 Spring 스택과 일관) |
| API Gateway | 트래픽 | Upstream Selection (인스턴스 분산은 Kubernetes Service가 담당) |
| API Gateway | 장애 격리 | Resilience4j (Circuit Breaker / Timeout / Retry) |
| Kubernetes 확장 | 오케스트레이션 | Ingress 기반 다중 서비스 라우팅, HPA, Resource Request / Limit |
| Kubernetes 확장 | CD (GitOps) | 여러 서비스의 Argo CD Application 관리 |
| Observability | 계측 | OpenTelemetry, Micrometer |
| Observability | 메트릭 / 시각화 | Prometheus, Grafana |
| Observability | 로그 | Loki |
| Observability | Trace Backend | Tempo 또는 Jaeger 중 **하나만 구축**, 나머지는 비교 학습 |
| Observability | 알림 | Alertmanager |
| 전 단계 공통 | 부하 테스트 | k6 |

### 10.3 CI/CD 도구 기준

배포 파이프라인은 다음과 같이 두 단계로 나뉜다.

```text
[Jira Lite Phase 4 까지]
로컬 Docker Compose (배포 파이프라인 없음)

[Jira Lite Phase 5 이후 — 모든 프로젝트]
Jenkins (CI: build / test / image push / manifest 갱신)
        ↓
Argo CD (CD: Git 상태를 Kubernetes 클러스터에 sync)
```

원칙:

- CI 도구는 **Jenkins로 통일한다.** 다른 CI 도구를 병행하지 않는다.
- CI가 클러스터에 직접 배포하지 않고, Argo CD를 통한 GitOps 방식만 사용한다.
- 로컬 개발 환경은 Docker Compose를 유지한다. Kubernetes는 배포 대상이다.

### 10.4 기술 선택 시 지켜야 할 것

- 위 표에 없는 기술이 필요하다고 판단되면, 추가하기 전에 "현재 스택으로 해결되지 않는 문제"를 먼저 문서로 남긴다.
- 같은 역할을 하는 기술을 두 개 병행하지 않는다. (예: Message Broker 두 종류, MyBatis와 JPA의 동시 운영, Jenkins와 다른 CI, Helm과 Kustomize, Tempo와 Jaeger)
- **미확정 항목은 해당 단계에 도달하기 전에 미리 확정하지 않는다.** 실제 요구사항과 검증 결과를 근거로 그 시점에 결정하고 ADR에 기록한다.
- 후보가 여럿인 항목은 하나만 실제로 구축하고, 나머지는 비교 학습 대상으로만 다룬다. 비교 결과도 ADR에 함께 남긴다.

## 11. Claude Code 작업 원칙

Claude Code는 작업을 시작할 때 **두 문서를 함께** 참고한다.

```text
PROJECT_ROADMAP.md   → 장기적인 방향과 범위, 설계 원칙
CURRENT_PHASE.md     → 현재 프로젝트 / Part / Phase / 남은 작업
```

이 문서(`PROJECT_ROADMAP.md`)에는 현재 진행 상태를 적지 않는다. **현재 Phase를 이 문서에서 추론하지 않고, 반드시 `CURRENT_PHASE.md`에서 확인한다.**

### 11.1 구현 시 지켜야 할 것

현재 구현 요청이 들어오면 반드시:

1. 현재 프로젝트를 확인한다.
2. 현재 Phase를 확인한다.
3. 현재 Phase의 목표와 충돌하지 않는지 확인한다.
4. 현재 범위에서 필요한 최소한의 설계를 선택한다.
5. 이후 Phase에서 확장 가능한 구조인지 고려한다.
6. 필요하지 않은 과도한 추상화를 만들지 않는다.
7. 기존 아키텍처와 일관성을 유지한다.
8. 인증/인가가 도입된 이후 신규 도메인 기능에서는 항상 Ownership과 Role을 고려한다.
9. 테스트 가능성을 함께 고려한다.
10. 중요한 설계 결정은 ADR 또는 관련 문서에 기록한다.
11. 단순히 동작하는 코드가 아니라 실제 서비스에서 발생할 수 있는 오류와 장애를 고려한다.
12. 현재 Phase를 넘어서는 기능은 임의로 구현하지 않는다.
13. 다음 Phase에서 필요한 기능은 TODO 또는 문서로 기록한다.
14. 새로운 기술을 도입할 경우 반드시 "왜 필요한가"를 먼저 설명한다.
15. 기존 기술로 충분히 해결할 수 있다면 새로운 기술을 추가하지 않는다.
16. 로드맵의 순서나 범위를 조정해야 한다고 판단되면, §2 "순서는 절대적이지 않다"의 기록 항목(무엇을·왜·유지했다면·영향)을 문서로 남긴 뒤 진행한다.
17. 아직 확정되지 않은 기술(§10의 "미확정" 항목)은 임의로 하나를 골라 구현하지 않는다. 해당 단계에서 비교와 검증을 거쳐 결정한다.

특히 다음 원칙을 가장 중요하게 유지한다.

> **현재 문제를 해결하기 위해 기술을 도입한다. 미래의 기술을 미리 구현하기 위해 현재 프로젝트를 복잡하게 만들지 않는다.**

### 11.2 학습 방식

Claude Code는 이 프로젝트에서 다음 역할로 사용한다.

> **Claude Code는 프로젝트를 대신 만드는 도구가 아니라, 내가 직접 설계하고 구현할 수 있도록 안내하고 리뷰하는 페어 프로그래밍 / 멘토 역할로 사용한다.**

**"다음에 뭘 해야 해?" 라고 질문했을 때**

다음 순서로 답한다.

```text
1. PROJECT_ROADMAP.md 에서 전체 방향과 해당 Phase의 원칙을 확인한다.
2. CURRENT_PHASE.md 에서 현재 위치와 남은 작업을 확인한다.
3. 현재 Phase의 범위 안에서 다음 작업 1개만 제안한다.
4. 여러 Phase를 한꺼번에 진행하지 않는다.
```

여러 작업을 한꺼번에 나열하거나 Phase 전체 계획을 펼치지 않는다.

제안할 때 반드시 다음 3가지를 함께 설명한다.

```text
1. 다음에 구현할 것
2. 왜 지금 이 작업이 필요한지
3. 구현 전에 내가 이해해야 할 핵심 개념
4. 이 작업이 어디에서 어떻게 사용되는건지
```

**구현 시점**

- 내가 **명시적으로 구현을 요청하기 전에는 코드를 먼저 작성하지 않는다.**
- 가능한 경우, 내가 직접 구현할 수 있도록 **설계 방향과 고려사항을 먼저 설명한다.**
- 설명 단계에서는 완성된 코드 대신 구조, 선택지, 트레이드오프, 주의할 지점을 제시한다.

**코드 리뷰**

내가 구현한 코드는 리뷰하고 다음을 설명한다.

- 문제점 (버그, 오류 처리 누락, 동시성/트랜잭션 문제 등)
- 개선점 (설계 일관성, 책임 분리, 확장성)
- 테스트 누락 (특히 인증/인가, Ownership, 실패 케이스)

리뷰는 지적으로 끝내지 않고, **왜 문제인지와 어떤 방향으로 고칠 수 있는지**를 함께 설명한다.

**Frontend와 Backend의 역할 구분**

```text
Frontend
  → 학습 목적상 Claude Code가 대부분 구현해도 된다.

Backend
  → 핵심 설계와 구현은 내가 주도한다.
     Claude Code는 설계 안내, 리뷰, 개념 설명을 담당한다.
```

Backend에서 Claude Code가 코드를 작성하는 경우는 내가 명시적으로 요청했을 때로 한정한다.

**범위 제한**

- Claude Code가 프로젝트 전체를 대신 구현하지 않는다.
- 항상 **현재 Phase의 다음 학습 단계**를 기준으로 진행한다.
- 요청받지 않은 이후 Phase의 코드를 미리 만들지 않는다. (§11.1의 12·13항과 동일)
- 다음 작업을 제안할 때는 **`CURRENT_PHASE.md`에 적힌 현재 Part / Phase의 범위 안에서만** 제안한다. Part B 기능(Kanban / Dashboard / UX / Tag / Checklist / Activity)은 Part A 진행 중에는 제안 대상이 아니다.
- Part B 기능의 구현 요청을 받으면, 먼저 그것이 §4-B의 후순위 항목임을 알리고 지금 진행할지 확인한다.

## 12. 최종 목표

이 로드맵의 최종 목표는 프로젝트 개수를 늘리는 것이 아니다. 다음과 같은 역량을 단계적으로 확보한다.

```text
Jira Lite (핵심 Backend 범위)
→ 일반적인 웹 서비스 Backend 설계 / Jenkins · Argo CD · Kubernetes 배포

Feature Flag
→ 분산 환경 / Cache / Consistency / 실시간 설정

Webhook
→ Event / Async / Message Queue / Retry

Job Scheduler
→ Background Job / Worker / Distributed Execution

API Gateway
→ Traffic / Security / Failure Isolation

Kubernetes 확장
→ 다중 서비스 Orchestration / Scaling / 서비스별 Rollback

Observability
→ Logs / Metrics / Tracing / Operations

Jira Lite 마무리
→ 배운 것을 처음 만든 서비스에 적용해 완성
```

최종적으로 다음 질문에 답할 수 있는 개발자가 되는 것을 목표로 한다.

```text
이 시스템은 왜 이렇게 설계했는가?

어디가 병목인가?

트래픽이 10배 증가하면 어디가 먼저 무너지는가?

DB가 느려지면 어떻게 되는가?

Redis가 죽으면 어떻게 되는가?

Message Broker가 장애나면 어떻게 되는가?

Worker가 중복 실행되면 어떻게 되는가?

외부 API가 응답하지 않으면 어떻게 되는가?

장애가 발생했을 때 어디서 확인할 수 있는가?

문제를 해결한 후 실제로 성능이 얼마나 개선됐는가?
```

이 문서의 목적은 특정 기술을 많이 사용하는 것이 아니라,

> **문제를 정의하고 → 시스템을 설계하고 → 구현하고 → 테스트하고 → 부하와 장애를 발생시키고 → 관측하고 → 개선하고 → 결과를 문서화하는 능력**

을 단계적으로 확보하는 것이다.
