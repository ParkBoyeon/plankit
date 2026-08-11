# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 절대 규칙

- 작업을 시작하기 전에 반드시 `C:\Users\urp\Documents\dev-docs\PROJECT_ROADMAP.md` 파일을 읽고 참고한다.
- 이 로드맵은 장기 개발 방향(전체 순서, 현재 Phase, 다음 프로젝트)을 정의한다.
- 코드/기능 구현 요청이 들어오면:
  - 로드맵의 "13. 현재 진행 위치"를 확인하여 현재 Phase를 파악한다.
  - 현재 Phase의 목표와 범위를 벗어나는 기능은 임의로 구현하지 않는다.
  - 현재 Phase 범위를 넘는 요청은 구현 전에 사용자에게 확인하거나, 다음 Phase로 기록만 해둔다.
  - 이후 Phase에서 필요할 구조를 고려하되, 아직 필요하지 않은 과도한 추상화는 만들지 않는다.
  - 인증/인가 도입 이후에는 모든 신규 도메인 기능에서 Ownership과 Role을 고려한다.
- 로드맵 내용과 충돌하는 결정을 내려야 할 경우, 임의로 진행하지 말고 먼저 사용자에게 확인한다.

## Project overview

Jira Lite — a personal project/task management app (simplified Jira). Monorepo with a Vue 3 frontend and a Spring Boot + MyBatis backend. The backend REST API (Project and Task CRUD) is implemented and the frontend is wired to call it via axios (see Status below).

## Commands

### Frontend (`frontend/`)

```bash
cd frontend
npm install
npm run dev            # Vite dev server
npm run build           # type-check + vite build
npm run type-check      # vue-tsc --build
npm run lint             # oxlint --fix then eslint --fix
npm run format           # prettier --write src/
```

### Backend (`backend/`)

```bash
cd backend
docker compose up -d    # starts PostgreSQL on localhost:5434 (db: jira-lite, user: postgres, pw: password123)
./gradlew bootRun        # Spring Boot app on localhost:8092 (server.port in application.yaml)
./gradlew test           # run backend tests
./gradlew test --tests "com.jiralite.backend.BackendApplicationTests"   # run a single test class
```

## Architecture

### Status: backend CRUD API exists and the frontend is wired to it (Phase 6 done)

The Pinia stores (`frontend/src/stores/project.ts`, `frontend/src/stores/task.ts`) call the backend REST API through the shared axios client (`frontend/src/lib/api.ts`, `baseURL: http://localhost:8092/api`) instead of seeding mock data — `Projects.vue` and `TaskBoard.vue` trigger the fetch on `onMounted`. The backend has full REST CRUD for both `Project` and `Task` (see Backend structure below), with CORS opened up for the frontend dev origin via `WebConfig`. The backend still does not use DTOs, so controllers return/accept the `domain` objects directly (see the DTO note below) — the store code and component types line up with that shape as-is.

**Spring Boot version is pinned to 3.5.14 — do not bump to 4.x.** `mybatis-spring-boot-starter:3.0.4` (see `build.gradle`) is not compatible with Spring Boot 4.x's restructured autoconfigure packages: `MybatisAutoConfiguration`'s `@ConditionalOnSingleCandidate(DataSource)` fails to match, so `SqlSessionFactory` never gets created and every `@Mapper` interface fails to resolve as a bean (`NoSuchBeanDefinitionException`). If upgrading Spring Boot is ever necessary, a newer MyBatis starter compatible with Boot 4.x is a prerequisite.

### Frontend structure

- **Views** (`src/views/`) are routed directly with no nested layouts — `Dashboard.vue`, `Projects.vue`, `TaskBoard.vue` (Kanban board), `Calendar.vue`. Routes are defined in `src/router/index.ts`. A `Settings.vue` route is commented out (not yet implemented).
- **Stores** (`src/stores/`) use Pinia's setup-store syntax (`defineStore('name', () => {...})`) with `ref` state and plain functions as actions — not the options-API store style. `project.ts` and `task.ts` both seed mock data directly in the store; `Task.projectId` links a task to a project. Status/priority fields are string union types (e.g. `Project['status']` is `'READY' | 'ACTIVE' | 'DONE'`, `Task['status']` is `'TODO' | 'DOING' | 'DONE'`) — keep these in sync with the Kanban board columns in `TaskBoard.vue` and with the backend `schema.sql` `status`/`priority` VARCHAR columns if wiring up the API.
- Path alias `@` maps to `frontend/src` (configured in `vite.config.ts` and `tsconfig`).
- Styling is Tailwind CSS v4 via `@tailwindcss/vite` (no `tailwind.config.js` — v4 uses CSS-based config, check `src/assets/main.css`/`base.css` for `@theme`/`@import` directives).
- Linting runs oxlint first, then eslint (`npm run lint` = `lint:oxlint` then `lint:eslint`), both with `--fix`.
- `frontend/goal/` contains a static HTML mockup (`jira_lite_html.html`) used as a design reference — not part of the app build.

### Backend structure

- Package root: `com.jiralite.backend`, layered as `controller/` → `service/` → `mapper/` (interfaces only) → `resources/mapper/*.xml` (SQL), with plain DB-row-mapping classes in `domain/`.
- No interface+impl split for services — `ProjectService`/`TaskService` are concrete `@Service` classes directly (deliberate choice for this project's size; add an interface only if a second implementation is actually needed).
- **No DTOs yet**: controllers accept/return `domain` objects (`Project`, `Task`) directly via `@RequestBody`/return type. If adding request/response DTOs later, the conversion belongs in the `service` layer.
- Persistence: MyBatis, not JPA/Hibernate — mapper XML files live under `src/main/resources/mapper/*.xml` (per `mybatis.mapper-locations` in `application.yaml`) with `map-underscore-to-camel-case: true`, so DB columns like `start_date` map to Java/JSON `startDate`. `type-aliases-package: com.jiralite.backend.domain` lets mapper XML use bare class names (`resultType="Project"`) instead of FQNs.
- Mapper XML files **must use the DTD doctype**, not an XSD `xmlns` attribute — `<mapper xmlns="...">` fails at runtime with a `SAXParseException` inside `SqlSessionFactoryBean`. Always start mapper XML with:
  ```xml
  <?xml version="1.0" encoding="UTF-8" ?>
  <!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "https://mybatis.org/dtd/mybatis-3-mapper.dtd">
  <mapper namespace="com.jiralite.backend.mapper.XxxMapper">
  ```
- `@Mapper` interfaces are auto-scanned by `mybatis-spring-boot-starter` from the `@SpringBootApplication` package downward — no `@MapperScan` needed as long as mapper interfaces stay under `com.jiralite.backend`.
- `schema.sql` defines `projects` and `tasks` tables (Postgres). `tasks.project_id` is a FK to `projects.id`. Both tables use `status`/`priority` as free-form `VARCHAR`, backed by Java enums on the domain side (`ProjectStatus`, `TaskStatus`, `Priority`) — MyBatis maps enum ↔ VARCHAR automatically via `enum.name()`, matching the frontend's TypeScript unions above.
- Lombok is available (`compileOnly`/`annotationProcessor`) — domain classes use `@Getter @Setter`, not `@Data`.
- CRUD pattern to follow for any new resource: `domain` class + enum(s) → `Mapper` interface → `Mapper.xml` (`findAll`/`findById`/`insert`/`update`/`delete`) → `Service` (thin delegation) → `RestController` (`@RequestMapping` base path, `@PathVariable`/`@RequestBody` per method). CORS and global exception handling (`@RestControllerAdvice`) are not set up yet.

## Roadmap (post-Phase 6)

Phase 1–6 (see README checklist) are done through frontend↔backend wiring. Remaining phases continue the same numbering — decided foundation-first rather than feature-first, since new endpoints added in later phases should be built on DTOs/validation/auth from day one instead of retrofitting them afterward. Full detail lives in the external roadmap at `Documents/dev-docs/PROJECT_ROADMAP.md` (check it before starting new work — it's the source of truth for the current phase):

7. **Backend 기반** ← current phase — DTO 도입 (controllers currently return/accept `domain` objects directly, see DTO note above), `@RestControllerAdvice` 전역 예외 처리, Validation (`@Valid`), API 응답 형식 통일, DB migration 도구 도입 (Flyway 등, `schema.sql` 수동 관리 대체).
8. **인증/인가** — 로그인(JWT 등), `User` 도메인 추가, `Project`/`Task`에 소유자 필드, 관리자 role 기반 인가. Schema/엔드포인트가 아직 적을 때 넣는 게 비용이 가장 쌈.
9. **Task 고도화** — Task 상세 모달, Task 수정, 검색, 필터, 태그, 마감일, Checklist.
10. **Kanban DnD** — Drag & Drop, Task 순서 저장, 상태 변경 API, 필터 연동, 카드 UI 개선.
11. **Dashboard** — 완료율, Overdue, 주간 통계, 프로젝트별 통계, 차트, 관리자 전용 통계.
12. **기록/생산성** — Activity Log, 반복 Task, 시간 기록, 주간 회고.
13. **UX** — Dark Mode, Command Palette, Toast, Confirm Modal, Loading Skeleton, Empty State, Error State, Keyboard Shortcut. API 스펙이 안정된 뒤에 하는 게 재작업이 적음.
14. **Pagination / Integration Test / Docker** — 목록 API Pagination, 검색/필터 API 확장, 통합 테스트, Docker로 전체 실행 환경 구성.