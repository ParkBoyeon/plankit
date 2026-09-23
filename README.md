# Jira Lite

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
- Spring Boot 3.5
- Spring Security + JWT (Access Token) / HttpOnly 쿠키 Refresh Token
- MyBatis
- PostgreSQL
- Flyway
- Gradle
- JUnit 5 + Testcontainers (Integration Test)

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
Jira Lite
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

Jira Lite는 한 번에 완성하지 않는다. 핵심 Backend 범위(**Part A**)를 먼저 끝내고 다음 프로젝트로 넘어간 뒤, 전체 프로젝트를 마친 후 돌아와 나머지를 마무리한다(**Part B**).

#### Part A — 지금 완료할 핵심 Backend 범위

- [x] 초기 구축 — Layout / Router / Sidebar, Project · Task CRUD, Kanban, Dashboard, Calendar, Spring Boot + PostgreSQL
- [x] Phase 1 - Backend 기반 (DTO / Validation / 전역 예외 처리 / 응답 형식 / Request ID / Flyway)
- [x] Phase 2 - 인증 / 인가 (Spring Security, JWT, Refresh Token, Role, Ownership)
- [x] Phase 3 - Task 핵심 CRUD / 멤버십 / 검색 / 필터 / 정렬
- [ ] **Phase 4 - Pagination / Integration Test (Testcontainers) / Docker** ← 진행 중 (Docker 남음)
- [ ] Phase 5 - CI/CD (Jenkins / Kubernetes / Argo CD)

#### Part B — 전체 프로젝트 완료 후 Jira Lite 마무리

- [ ] Phase F1 - Tag / Checklist
- [ ] Phase F2 - Kanban Drag & Drop (순서 저장, Transaction, 동시성)
- [ ] Phase F3 - Dashboard 통계
- [ ] Phase F4 - Activity History / 생산성
- [ ] Phase F5 - UX (Loading, Empty / Error State, Toast, Confirm)

## 실행 방법

**Frontend**

```bash
cd frontend
npm install
npm run dev               # http://localhost:5173
```

**Backend**

```bash
docker compose up -d       # 저장소 루트에서 — PostgreSQL(5434) + Backend(8092)

# 백엔드를 로컬에서 직접 띄우려면 (DB 는 위 compose 의 postgres 를 쓴다)
cd backend
./gradlew bootRun          # Spring Boot 실행 (localhost:8092), Flyway 가 migration 을 적용한다
./gradlew test             # Integration Test — Docker 필요(Testcontainers 가 테스트용 PostgreSQL 을 띄운다)
```

API 문서(Swagger UI): http://localhost:8092/swagger-ui.html

## 프로젝트 구조

```
jira-lite/
├── dev-docs/
│   ├── PROJECT_ROADMAP.md     # 전체 계획
│   └── CURRENT_PHASE.md       # 현재 진행 상태, 설계 결정 기록
├── frontend/                  # Vue 3 프로젝트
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
    ├── docker-compose.yml     # 개발용 PostgreSQL 컨테이너
    └── src/
        ├── main/
        │   ├── java/com/jiralite/backend/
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
        └── test/java/com/jiralite/backend/
            └── integration/       # Testcontainers 기반 Integration Test
```
