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
- Spring Boot
- MyBatis
- PostgreSQL
- Gradle

## 주요 기능

- 프로젝트 관리 (생성 / 수정 / 삭제)
- Task 관리 (Kanban Board)
- 진행 상태 관리
- 일정 관리 (Calendar)
- Dashboard (진행률 통계)

## 메뉴 구조

```
Jira Lite
├── Dashboard
├── Projects
├── Kanban Board
├── Calendar
└── Settings
```

## 개발 진행 현황

### 초기 구축 (완료)

- [x] 기본 구조 (Layout, Router, Sidebar)
- [x] Project CRUD
- [x] Task CRUD, Kanban Board
- [x] Dashboard, Calendar
- [x] Spring Boot 프로젝트 뼈대, PostgreSQL 연동
- [x] Frontend ↔ Backend API 연결

### 이후 로드맵

기능을 먼저 늘리지 않고 Backend 기반부터 다진다. 뒤에 추가될 API가 DTO / Validation / 인증 위에서 처음부터 만들어지도록 하기 위해서다.

Jira Lite는 한 번에 완성하지 않는다. 핵심 Backend 범위(**Part A**)를 먼저 끝내고 다음 프로젝트로 넘어간 뒤, 전체 프로젝트를 마친 후 돌아와 나머지를 마무리한다(**Part B**).

상세 내용은 외부 문서에 있다. 전체 계획은 `PROJECT_ROADMAP.md`, 현재 진행 상태는 `CURRENT_PHASE.md`가 기준이다.

#### Part A — 지금 완료할 핵심 Backend 범위

- [ ] **Phase 1 - Backend 기반** ← 진행 중
  - [x] DTO 도입 (Request / Response 분리)
  - [x] Validation (`@Valid`, 필수값 / 길이 / 잘못된 상태값·날짜)
  - [x] `@RestControllerAdvice` 전역 예외 처리
  - [x] API 응답 형식 통일 (`{ success, data, error }`)
  - [ ] Structured Logging / Request ID
  - [ ] Phase 1-A - Persistence 전략 (MyBatis 중심, JPA는 이후 비교 구현)
  - [ ] Phase 1-B - Flyway Migration 전환 (`schema.sql` 대체)
- [ ] Phase 2 - 인증 / 인가 (Spring Security, JWT, Role, Ownership)
- [ ] Phase 3 - Task 핵심 CRUD / 검색 / 필터 / 정렬
- [ ] Phase 4 - Pagination / Integration Test (Testcontainers) / Docker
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
npm run dev
```

**Backend**

```bash
cd backend
docker compose up -d      # PostgreSQL 실행 (localhost:5434)
./gradlew bootRun          # Spring Boot 실행 (localhost:8092)
```

## 프로젝트 구조

```
jira-lite/
├── frontend/                  # Vue 3 프로젝트
│   └── src/
│       ├── components/
│       │   └── Sidebar.vue
│       ├── views/
│       │   ├── Dashboard.vue
│       │   ├── Projects.vue
│       │   ├── TaskBoard.vue
│       │   ├── Calendar.vue
│       │   └── Settings.vue
│       ├── stores/
│       │   ├── project.ts
│       │   └── task.ts
│       └── router/
│           └── index.ts
└── backend/                   # Spring Boot 프로젝트
    ├── docker-compose.yml     # PostgreSQL 컨테이너
    └── src/main/
        ├── java/com/jiralite/backend/
        │   ├── controller/    # REST API
        │   ├── service/       # 비즈니스 로직, DTO ↔ Domain 변환
        │   ├── mapper/        # MyBatis Mapper 인터페이스
        │   ├── domain/        # DB Row 매핑 객체, Enum
        │   ├── dto/           # Request / Response DTO
        │   ├── exception/     # 도메인 예외, 전역 예외 처리
        │   └── config/        # CORS 등
        └── resources/
            ├── application.yaml
            ├── schema.sql     # Phase 1-B에서 Flyway로 전환 예정
            └── mapper/        # MyBatis SQL XML
```