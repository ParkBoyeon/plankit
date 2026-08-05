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

**Backend (예정)**
- Spring Boot
- Spring Data JPA
- MySQL
- JWT Authentication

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

- [x] Phase 1 - 기본 구조 (Layout, Router, Sidebar)
- [x] Phase 2 - Project CRUD
- [ ] Phase 3 - Task CRUD
- [ ] Phase 4 - Kanban Board (Drag & Drop)
- [ ] Phase 5 - Dashboard
- [ ] Phase 6 - Spring Boot 연결

## 실행 방법

```bash
cd frontend
npm install
npm run dev
```

## 프로젝트 구조

```
jira-lite/
├── frontend/          # Vue 3 프로젝트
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
└── backend/           # Spring Boot 프로젝트 (예정)
```