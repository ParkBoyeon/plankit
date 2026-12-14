
# Plankit

프로젝트와 작업(Task)을 관리하는 웹 기반 프로젝트 관리 서비스입니다.

Java와 Spring Boot를 기반으로 REST API를 개발하고, 인증·인가, 데이터 정합성, 트랜잭션 처리 및 서비스 실행 환경을 직접 설계하고 구현했습니다.

기능 구현뿐만 아니라 예외 상황과 실패 시나리오를 고려한 설계, 통합 테스트를 통한 검증에 중점을 두었습니다.

## 핵심 구현 경험

- JWT 기반 인증 및 Refresh Token Rotation, 토큰 재사용 탐지
- 사용자 역할과 프로젝트 소유권·멤버십 기반 접근 제어
- 트랜잭션을 활용한 멤버십 및 Task 담당자 데이터 정합성 관리
- DB 제약조건을 활용한 중복 요청 및 경합 상황 대응
- 동적 검색 조건, 정렬 및 페이지네이션 구현
- Testcontainers 기반 PostgreSQL 통합 테스트
- Docker Compose 및 nginx 기반 서비스 실행 환경 구성

## 기술 스택

| 구분 | 기술 |
| --- | --- |
| Backend | Java 21, Spring Boot 3.5, Spring Security, MyBatis |
| Database | PostgreSQL, Flyway |
| Frontend | Vue 3, TypeScript, Vite, Vue Router, Pinia, Tailwind CSS |
| Test | JUnit 5, Testcontainers, MockMvc |
| Build | Gradle, npm |
| Infra | Docker, Docker Compose, nginx |
| API Documentation | Swagger UI |

## 시스템 아키텍처

```mermaid
flowchart TD
    A[Browser] --> B["nginx :3000"]
    B -->|Static Resources| C[Vue SPA]
    B -->|/api| D["Spring Boot :8092"]
    D --> E[Controller]
    E --> F[Service]
    F --> G[MyBatis Mapper]
    G --> H[(PostgreSQL)]
    I[Flyway] -->|Schema Migration| H
```

- nginx를 통해 정적 리소스 제공 및 API 리버스 프록시 구성
- Controller, Service, Mapper 계층으로 책임 분리
- Flyway를 활용한 데이터베이스 스키마 버전 관리
- 환경변수를 활용한 로컬 및 컨테이너 실행 환경별 설정 관리
- Multi-stage Docker Build를 활용한 빌드 및 실행 환경 분리

## 주요 기능

| 기능 | 상세 내용 |
| --- | --- |
| 인증 | 회원가입, 로그인, 로그아웃, 토큰 갱신 |
| 권한 관리 | USER / ADMIN, 프로젝트 소유자 / 멤버 |
| 프로젝트 | 생성, 수정, 삭제, 멤버 추가 및 제거 |
| Task | 생성, 수정, 삭제, 상태 변경, 담당자 지정 |
| 검색 | 키워드, 상태, 우선순위, 프로젝트, 담당자, 날짜 필터 |
| 목록 조회 | 정렬 및 페이지네이션 |
| Kanban | 상태별 Task 조회 및 상태 이동 |
| Calendar | 일정 조회 |
| Dashboard | 진행률 조회 |
| 관리자 | 사용자 목록 조회 |

## 핵심 설계 및 구현

### 1. 인증 및 Refresh Token 재사용 탐지

Access Token과 Refresh Token의 역할을 분리하고, 토큰 탈취 및 재사용 상황에 대응할 수 있도록 인증 구조를 구현했습니다.

- Access Token은 클라이언트 메모리에 저장
- Refresh Token은 HttpOnly 쿠키에 저장
- Refresh Token 원문 대신 해시값을 DB에 저장
- 토큰 갱신 시 기존 Refresh Token을 사용 처리하고 새로운 토큰 발급
- 이미 사용된 토큰의 재사용이 확인되면 동일한 Token Family 무효화
- 다른 로그인 세션의 Token Family에는 영향을 주지 않도록 분리

재사용 탐지 후 인증 예외가 발생하더라도 토큰 무효화가 롤백되지 않도록 별도의 서비스에 `REQUIRES_NEW` 트랜잭션을 적용했습니다.

```mermaid
flowchart TD
    A[Refresh 요청] --> B[토큰 조회 및 검증]
    B --> C{이미 사용된 토큰인가?}
    C -->|Yes| D[동일 Token Family 무효화]
    D --> E[401 응답]
    C -->|No| F[만료 및 폐기 여부 확인]
    F -->|유효| G[기존 토큰 사용 처리]
    G --> H[새 Refresh Token 발급]
    H --> I[새 Access Token 및 쿠키 반환]
    F -->|유효하지 않음| E
```

관련 코드:

- `RefreshTokenService`
- `RefreshTokenRevocationService`
- `RefreshTokenIntegrationTest`

### 2. 역할 및 프로젝트 기반 접근 제어

사용자 역할뿐만 아니라 프로젝트 소유권과 멤버십을 기준으로 접근 권한을 구분했습니다.

- USER / ADMIN 역할 기반 접근 제어
- 프로젝트 소유자 및 멤버의 조회 권한 확인
- 프로젝트 관리 권한과 조회 권한 분리
- 프로젝트 참여자를 기준으로 Task 담당자 관리
- 서비스 계층에서 프로젝트 접근 규칙 관리

### 3. 트랜잭션 및 데이터 정합성

프로젝트 멤버 제거 시 해당 멤버가 담당하던 Task의 담당자 정보도 함께 해제해야 합니다.

두 작업이 독립적으로 처리되면 프로젝트 참여자가 아닌 사용자가 Task 담당자로 남을 수 있으므로, 하나의 트랜잭션으로 처리했습니다.

```mermaid
flowchart TD
    A[멤버 제거 요청] --> B[관리 권한 확인]
    B --> C[멤버 삭제]
    C --> D[Task 담당자 해제]
    D -->|성공| E[Commit]
    D -->|실패| F[Rollback]
    F --> G[기존 멤버 정보 유지]
```

- 멤버 삭제와 Task 담당자 해제를 동일 트랜잭션에서 처리
- 담당자 해제 실패 시 멤버 삭제까지 롤백
- 이미 제거된 멤버에 대한 재요청은 성공 응답을 반환하도록 멱등성 고려
- 통합 테스트에서 의도적으로 예외를 발생시켜 롤백 여부 검증

관련 코드:

- `ProjectMemberService`
- `TransactionIntegrationTest`

### 4. DB 제약조건을 활용한 경합 대응

애플리케이션의 사전 검증만으로는 검증과 DB 변경 사이에 발생하는 경합 상황을 완전히 방지할 수 없습니다.

- 중복 멤버 추가 요청에 대해 DB 기본키 제약조건 활용
- 중복 키 예외를 도메인 예외 및 HTTP 409 응답으로 변환
- 프로젝트 삭제 시 Task 존재 여부 확인
- 사전 확인 이후 Task가 생성되는 상황에 대비해 외래키 제약조건 위반 처리
- 경합 상황에서도 일관된 오류 응답을 반환하도록 구성

### 5. 검색 및 페이지네이션

MyBatis 동적 SQL을 활용하여 다양한 Task 검색 조건을 처리했습니다.

- 키워드 및 다중 필터 검색
- 상태, 우선순위, 프로젝트, 담당자, 날짜 조건
- 정렬 및 페이지네이션
- 사용자 접근 권한을 고려한 조회
- 전체 건수와 페이지 정보를 포함한 응답 구성

## 테스트 및 검증

JUnit 5, MockMvc, Testcontainers를 활용하여 실제 PostgreSQL 환경을 기반으로 통합 테스트를 작성했습니다.

정상 요청뿐만 아니라 인증 실패, 권한 위반, 데이터 정합성 및 예외 상황을 검증 대상으로 포함했습니다.

| 검증 영역 | 주요 검증 내용 |
| --- | --- |
| 인증 | 회원가입 및 로그인 |
| Refresh Token | 토큰 회전, 재사용 탐지, Family 무효화, 로그아웃 |
| 프로젝트 권한 | 소유권 및 접근 권한 |
| 멤버십 | 멤버 추가 및 제거 |
| Task | Task 관련 API |
| 검색 | 검색 조건 및 필터 |
| 페이지네이션 | 목록 조회 및 페이지 처리 |
| 트랜잭션 | 담당자 해제 실패 시 멤버 삭제 롤백 |
| 경합 대응 | 프로젝트 삭제 시 FK 위반 및 오류 응답 |

테스트 실행:

```bash
cd backend
./gradlew test
```

Testcontainers가 테스트용 PostgreSQL을 실행하므로 Docker 실행 환경이 필요합니다.

## 트러블슈팅

### nginx 리버스 프록시 환경에서 로그인 403 발생

**문제**

로컬 개발 환경에서는 정상적으로 로그인되지만 nginx를 거치는 환경에서는 403 응답이 발생했습니다.

**원인**

프록시를 거치는 과정에서 Host 헤더가 변경되어 백엔드의 Origin 판단 결과가 달라지는 것을 확인했습니다.

**해결**

허용 Origin 목록을 추가하는 대신 nginx에서 원래 요청의 Host 헤더를 전달하도록 수정했습니다.

### 로컬과 컨테이너 환경의 시간 불일치

**문제**

로컬(KST)과 컨테이너(UTC)에서 동일한 데이터베이스에 기록하는 시각이 9시간 차이 나는 문제가 발생했습니다.

**원인 분석**

애플리케이션 실행 환경별 타임존 차이를 확인했습니다.

상세 분석 및 검증 과정은 개발 기록에 정리했습니다.

### Docker 환경에서 npm ci 실패

**문제**

로컬에서는 정상적으로 의존성을 설치할 수 있지만 Docker 이미지 빌드 과정에서 `npm ci`가 실패했습니다.

**원인**

의존성 설치에 필요한 `.npmrc`가 `npm ci` 실행 이후에 복사되는 Dockerfile 구성 문제였습니다.

**해결**

설정 파일 복사와 의존성 설치 순서를 변경했습니다.

## 실행 방법

### Docker Compose

저장소 루트에서 실행합니다.

```bash
docker compose up -d --build
```

| 서비스 | 접속 주소 |
| --- | --- |
| Frontend | http://localhost:3000 |
| Backend | http://localhost:8092 |
| PostgreSQL | localhost:5434 |
| Swagger UI | http://localhost:8092/swagger-ui.html |

데이터베이스 데이터는 `plankit_postgres_data` 볼륨에 유지됩니다.

### 로컬 개발 환경

PostgreSQL 실행:

```bash
docker compose up -d postgres
```

Backend 실행:

```bash
cd backend
./gradlew bootRun
```

Frontend 실행:

```bash
cd frontend
npm install
npm run dev
```

Frontend: http://localhost:5173

## 프로젝트 구조

```text
plankit/
├── backend/
│   ├── Dockerfile
│   └── src/
│       ├── main/
│       │   ├── java/com/plankit/backend/
│       │   │   ├── controller/
│       │   │   ├── service/
│       │   │   ├── mapper/
│       │   │   ├── domain/
│       │   │   ├── dto/
│       │   │   ├── security/
│       │   │   ├── exception/
│       │   │   ├── filter/
│       │   │   ├── typehandler/
│       │   │   └── config/
│       │   └── resources/
│       │       ├── db/migration/
│       │       └── mapper/
│       └── test/
│           └── java/com/plankit/backend/integration/
├── frontend/
│   ├── Dockerfile
│   ├── nginx.conf
│   └── src/
├── k8s/
├── e2e/
├── dev-docs/
└── docker-compose.yml
```

## 개발 진행 현황

- [x] Backend 기반 및 공통 응답 구조
- [x] 인증 및 인가
- [x] 프로젝트, 멤버십 및 Task 관리
- [x] 검색, 필터, 정렬 및 페이지네이션
- [x] 통합 테스트
- [x] Docker Compose 실행 환경
- [ ] Kubernetes 및 CI/CD 환경 구성 (진행 중)

현재 로컬 Kubernetes 클러스터(kind)와 로컬 이미지 레지스트리 구성을 완료했으며, Jenkins 및 Argo CD를 활용한 CI/CD 환경 구축을 진행하고 있습니다.

## 개발 및 설계 기록

기술 선택의 이유, 설계 과정, 발견한 문제 및 검증 결과를 문서로 관리합니다.

- [전체 개발 계획](dev-docs/PROJECT_ROADMAP.md)
- [현재 진행 상태 및 개발 기록](dev-docs/CURRENT_PHASE.md)
- [로컬 Kubernetes 클러스터 및 레지스트리 선택](dev-docs/adr/0001-local-k8s-cluster.md)
- [Kustomize 선택 기록](dev-docs/adr/0002-kustomize.md)
