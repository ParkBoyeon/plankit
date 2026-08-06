# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project overview

Jira Lite — a personal project/task management app (simplified Jira). Monorepo with a Vue 3 frontend and a Spring Boot backend that are not yet wired together (see Status below).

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
./gradlew bootRun        # Spring Boot app on localhost:8080
./gradlew test           # run backend tests
./gradlew test --tests "com.jiralite.backend.BackendApplicationTests"   # run a single test class
```

## Architecture

### Status: frontend and backend are not yet connected

The frontend currently runs entirely on mock, in-memory data held in Pinia stores (`frontend/src/stores/project.ts`, `frontend/src/stores/task.ts`) — there is no HTTP client wiring to the backend yet. The backend is a Spring Boot skeleton: `BackendApplication.java`, `application.yaml`, and `schema.sql` exist, but there are no controllers, MyBatis mappers, or domain classes yet. When implementing "Phase 6" (API integration) work, both the Pinia store actions and a corresponding backend controller/mapper layer will need to be built out together.

Note: `application.yaml` currently has both a `mybatis` config block and a leftover `spring.jpa` block (`ddl-auto: create`, Hibernate dialect) even though MyBatis, not JPA/Hibernate, is the declared persistence layer (see `build.gradle` — only `mybatis-spring-boot-starter` is a dependency, no `spring-boot-starter-data-jpa`). Treat the JPA config as stale unless a JPA dependency is intentionally added.

### Frontend structure

- **Views** (`src/views/`) are routed directly with no nested layouts — `Dashboard.vue`, `Projects.vue`, `TaskBoard.vue` (Kanban board), `Calendar.vue`. Routes are defined in `src/router/index.ts`. A `Settings.vue` route is commented out (not yet implemented).
- **Stores** (`src/stores/`) use Pinia's setup-store syntax (`defineStore('name', () => {...})`) with `ref` state and plain functions as actions — not the options-API store style. `project.ts` and `task.ts` both seed mock data directly in the store; `Task.projectId` links a task to a project. Status/priority fields are string union types (e.g. `Project['status']` is `'READY' | 'ACTIVE' | 'DONE'`, `Task['status']` is `'TODO' | 'DOING' | 'DONE'`) — keep these in sync with the Kanban board columns in `TaskBoard.vue` and with the backend `schema.sql` `status`/`priority` VARCHAR columns if wiring up the API.
- Path alias `@` maps to `frontend/src` (configured in `vite.config.ts` and `tsconfig`).
- Styling is Tailwind CSS v4 via `@tailwindcss/vite` (no `tailwind.config.js` — v4 uses CSS-based config, check `src/assets/main.css`/`base.css` for `@theme`/`@import` directives).
- Linting runs oxlint first, then eslint (`npm run lint` = `lint:oxlint` then `lint:eslint`), both with `--fix`.
- `frontend/goal/` contains a static HTML mockup (`jira_lite_html.html`) used as a design reference — not part of the app build.

### Backend structure

- Package root: `com.jiralite.backend`.
- Persistence: MyBatis (mapper XML files expected under `src/main/resources/mapper/*.xml`, per `mybatis.mapper-locations` in `application.yaml`) with `map-underscore-to-camel-case: true`, so DB columns like `start_date` map to Java/JSON `startDate`.
- `schema.sql` defines `projects` and `tasks` tables (Postgres). `tasks.project_id` is a FK to `projects.id`. Both tables use `status` as a free-form `VARCHAR` with app-level enum values matching the frontend's TypeScript unions above.
- Lombok is available (`compileOnly`/`annotationProcessor`) for entity/DTO boilerplate.