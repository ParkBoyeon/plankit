# Plankit

개인 프로젝트와 작업(Task)을 관리하는 프로젝트 관리 서비스.
Jira의 핵심 기능을 개인 개발자 관점으로 축소하여 구현한다.

## 기술 스택

**Frontend**
- Vue 3
- TypeScript
- Vite
- Vue Router
- Pinia
- Tailwind CSS

**Backend**
- Java 21
- Spring Boot 3.5
- Spring Security + JWT (Access Token) / HttpOnly 쿠키 Refresh Token
- MyBatis
- PostgreSQL
- Flyway
- Gradle
- JUnit 5 + Testcontainers (Integration Test)

**Infra**
- Docker / Docker Compose (multi-stage 이미지)
- nginx (정적 파일 서빙 + `/api` 리버스 프록시)
- kind (로컬 Kubernetes) + 로컬 이미지 레지스트리 — Phase 5 진행 중

## 아키텍처

```
브라우저 ──▶ nginx (frontend, :3000)
              ├─ /       → Vue 빌드 결과 (SPA, history mode)
              └─ /api/*  → backend:8092 로 프록시 (같은 Origin → CORS 불필요)
                              │
                    Spring Boot (controller → service → mapper → MyBatis XML)
                              │
                    PostgreSQL (Flyway 로 스키마 버전 관리)
```

- 인증: Access Token 은 메모리에만 보관, Refresh Token 은 HttpOnly 쿠키. Refresh 시 토큰을 회전하고 재사용을 탐지한다
- 설정은 이미지에 넣지 않는다. `application.yaml` 은 로컬 개발 기본값, 컨테이너용 값은 환경변수로 덮어쓴다

## 설계 기록

주요 결정과 그 이유, 검증 과정은 문서로 남긴다.

- `dev-docs/CURRENT_PHASE.md` — Phase 별 결정 / 발견한 문제 / 검증 결과
- `dev-docs/adr/0001-local-k8s-cluster.md` — 로컬 클러스터와 레지스트리 선택 (kind + 로컬 레지스트리)
- `dev-docs/adr/0002-kustomize.md` — 매니페스트 관리 도구 선택 (Kustomize)

기록된 문제 해결 예시

- nginx 프록시를 거쳐도 403 이 나던 문제 — 백엔드가 `Host` 헤더로 Origin 을 판단하는 것을 확인하고, 허용 목록을 늘리는 대신 원래 Host 를 그대로 넘겨 해결
- 컨테이너(UTC)와 로컬(KST)이 같은 DB 에 9시간 어긋난 시각을 남기던 문제
- `npm ci` 가 Docker 빌드에서만 실패하던 문제 — `.npmrc` 가 설치 이후에 복사되던 순서 문제

## 주요 기능

- 회원가입 / 로그인 / 로그아웃 (Access Token + Refresh Token 회전, 재사용 탐지)
- 권한 — USER / ADMIN, 프로젝트 소유자 / 멤버
- 프로젝트 관리 (생성 / 수정 / 삭제, 멤버 초대 / 제거)
- Task 관리 (Kanban Board, 상태 이동, 담당자 지정)
- Task 검색 — 키워드 / 필터(상태, 우선순위, 프로젝트, 담당자, 마감일, 생성일) / 정렬 / 페이지
- 일정 관리 (Calendar)
- Dashboard (진행률 통계)
- 관리자 — 사용자 목록

## 메뉴 구조

```
Plankit
├── (로그인 / 회원가입)
├── Dashboard
├── Projects
├── Kanban
├── Task 검색
├── Calendar
└── 사용자 (관리자) — ADMIN 만
```

## 개발 진행 현황

전체 계획은 `dev-docs/PROJECT_ROADMAP.md`, 현재 진행 상태는 `dev-docs/CURRENT_PHASE.md`가 기준이다. 아래는 요약이며, 둘이 다르면 `CURRENT_PHASE.md`를 따른다.

Plankit은 한 번에 완성하지 않는다. 핵심 Backend 범위(**Part A**)를 먼저 끝내고 다음 프로젝트로 넘어간 뒤, 전체 프로젝트를 마친 후 돌아와 나머지를 마무리한다(**Part B**).

#### Part A — 지금 완료할 핵심 Backend 범위

- [x] 초기 구축 — Layout / Router / Sidebar, Project · Task CRUD, Kanban, Dashboard, Calendar, Spring Boot + PostgreSQL
- [x] Phase 1 - Backend 기반 (DTO / Validation / 전역 예외 처리 / 응답 형식 / Request ID / Flyway)
- [x] Phase 2 - 인증 / 인가 (Spring Security, JWT, Refresh Token, Role, Ownership)
- [x] Phase 3 - Task 핵심 CRUD / 멤버십 / 검색 / 필터 / 정렬
- [x] Phase 4 - Pagination / Integration Test (Testcontainers) / Docker
- [ ] **Phase 5 - CI/CD (Jenkins / Kubernetes / Argo CD)** ← 진행 중 (로컬 클러스터 / 레지스트리 구성 완료, 매니페스트 도구는 Kustomize 로 결정)

#### Part B — 전체 프로젝트 완료 후 Plankit 마무리

- [ ] Phase F1 - Tag / Checklist
- [ ] Phase F2 - Kanban Drag & Drop (순서 저장, Transaction, 동시성)
- [ ] Phase F3 - Dashboard 통계
- [ ] Phase F4 - Activity History / 생산성
- [ ] Phase F5 - UX (Loading, Empty / Error State, Toast, Confirm)

## 실행 방법

**전체 실행 (Docker Compose)**

```bash
docker compose up -d --build   # 저장소 루트에서 — PostgreSQL(5434) + Backend(8092) + Frontend/nginx(3000)
```

브라우저에서 http://localhost:3000 접속. 데이터는 볼륨(`plankit_postgres_data`)에 유지된다.

**개발 모드**

```bash
docker compose up -d postgres   # DB 만 띄운다

cd backend
./gradlew bootRun          # Spring Boot 실행 (localhost:8092), Flyway 가 migration 을 적용한다
./gradlew test             # Integration Test — Docker 필요(Testcontainers 가 테스트용 PostgreSQL 을 띄운다)

cd frontend
npm install
npm run dev                # http://localhost:5173 (Vite 프록시가 /api 를 백엔드로 넘긴다)
```

API 문서(Swagger UI): http://localhost:8092/swagger-ui.html

## 프로젝트 구조

```
plankit/
├── docker-compose.yml         # postgres + backend + frontend(nginx)
├── dev-docs/
│   ├── PROJECT_ROADMAP.md     # 전체 계획
│   ├── CURRENT_PHASE.md       # 현재 진행 상태, 설계 결정 기록
│   └── adr/                   # 기술 선택 기록 (ADR)
├── k8s/                       # kind 클러스터 설정 / 기동 스크립트
├── e2e/                       # 브라우저 E2E 검증 스크립트
├── frontend/                  # Vue 3 프로젝트
│   ├── Dockerfile             # multi-stage (node 빌드 → nginx 실행)
│   ├── nginx.conf             # SPA history mode + /api 프록시
│   └── src/
│       ├── components/
│       │   └── Sidebar.vue
│       ├── views/
│       │   ├── Login.vue
│       │   ├── Dashboard.vue
│       │   ├── Projects.vue
│       │   ├── TaskBoard.vue
│       │   ├── TaskSearch.vue
│       │   ├── Calendar.vue
│       │   └── AdminUsers.vue
│       ├── stores/
│       │   ├── auth.ts
│       │   ├── project.ts
│       │   └── task.ts
│       ├── lib/
│       │   └── api.ts         # axios client, 토큰 / refresh 처리
│       └── router/
│           └── index.ts
└── backend/                   # Spring Boot 프로젝트
    ├── Dockerfile             # multi-stage (JDK 빌드 → JRE 실행)
    └── src/
        ├── main/
        │   ├── java/com/plankit/backend/
        │   │   ├── controller/    # REST API
        │   │   ├── service/       # 비즈니스 로직, 접근 규칙, DTO ↔ Domain 변환
        │   │   ├── mapper/        # MyBatis Mapper 인터페이스
        │   │   ├── domain/        # DB Row 매핑 객체, Enum
        │   │   ├── dto/           # Request / Response DTO
        │   │   ├── exception/     # 도메인 예외, 전역 예외 처리
        │   │   ├── security/      # JWT, 인증 필터, Refresh Token
        │   │   ├── filter/        # Request ID
        │   │   ├── typehandler/   # MyBatis 타입 핸들러
        │   │   └── config/        # Security / CORS, OpenAPI, 설정 값
        │   └── resources/
        │       ├── application.yaml
        │       ├── db/migration/  # Flyway V1 ~ V7
        │       └── mapper/        # MyBatis SQL XML
        └── test/java/com/plankit/backend/
            └── integration/       # Testcontainers 기반 Integration Test
```
