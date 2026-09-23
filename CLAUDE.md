# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 절대 규칙 — 개발 로드맵 및 현재 Phase 관리

이 프로젝트의 개발 방향과 현재 진행 상태는 아래 외부 문서를 기준으로 한다.

* 장기 개발 계획 / 전체 Phase 범위: `dev-docs/PROJECT_ROADMAP.md`
* 현재 활성 Phase: `dev-docs/CURRENT_PHASE.md`

두 문서는 **저장소 안(`dev-docs/`)에 있으며 코드와 함께 버전 관리된다.** 저장소 밖의 사본을 참조하지 않는다.

### 1. 작업 시작 전 반드시 읽는다

모든 작업을 시작하기 전에 반드시 다음 두 문서를 순서대로 읽는다.

1. `dev-docs/PROJECT_ROADMAP.md`
2. `dev-docs/CURRENT_PHASE.md`

두 문서를 읽지 않은 상태에서 구현, 설계 변경, 구조 변경을 시작하지 않는다.

### 2. 문서별 역할과 Source of Truth

각 문서의 역할은 명확하게 구분한다.

* `PROJECT_ROADMAP.md` → 전체 개발 계획, Phase 순서, 각 Phase의 목표와 범위
* `CURRENT_PHASE.md` → 현재 활성화된 Phase와 현재 Phase에서 수행할 작업
* `CLAUDE.md` → Claude Code가 따라야 하는 작업 규칙과 프로젝트 기술 가이드

현재 Phase는 반드시 `CURRENT_PHASE.md`를 기준으로 판단한다.

`CLAUDE.md`에 현재 Phase를 별도로 기록하거나 복제하지 않는다.

`PROJECT_ROADMAP.md`에 기록된 전체 Phase 중 현재 어떤 Phase를 진행하는지는 `CURRENT_PHASE.md`가 결정한다.

#### 3. CURRENT_PHASE.md 관리 규칙

`CURRENT_PHASE.md`는 현재 프로젝트의 실제 진행 상태를 나타내는 상태 문서다.

Claude Code는 작업 진행에 따라 `CURRENT_PHASE.md`의 **진행 상태를 업데이트할 수 있다.**
단, Claude Code가 현재 Phase 자체를 임의로 변경해서는 안 된다.

#### Claude Code가 수정할 수 있는 것

* 현재 Phase의 진행 상태
* 완료된 작업
* 진행 중인 작업
* 남은 작업
* 검증 결과
* 현재 Phase의 완료 여부에 대한 상태 기록

작업 결과에 따라 위 내용이 변경되었다면 작업 종료 시 `CURRENT_PHASE.md`를 최신 상태로 갱신한다.

#### Claude Code가 임의로 수정할 수 없는 것

* 현재 Phase 번호
* 다음 Phase로의 전환
* Phase의 목표나 범위
* `PROJECT_ROADMAP.md`에 정의된 Phase 내용

현재 Phase의 작업이 모두 완료되었다고 판단하더라도,
Claude Code가 자동으로 다음 Phase로 이동해서는 안 된다.

현재 Phase의 완료 조건을 충족했다고 판단되면
`CURRENT_PHASE.md`에 **현재 Phase가 완료되었음을 기록하고**,
다음 Phase로 전환하지 않은 상태로 사용자에게 알린다.

**Phase 전환은 사용자의 명시적인 승인 이후에만 수행한다.**

즉:

> 작업 진행 상태 업데이트 → Claude Code가 수행
> 현재 Phase 완료 판단 및 기록 → Claude Code가 수행
> 다음 Phase로 전환 → 사용자가 승인한 경우에만 수행

`CURRENT_PHASE.md`와 `PROJECT_ROADMAP.md`의 내용이 충돌할 경우
임의로 수정하거나 판단하지 말고 사용자에게 확인한다.


### 4. 현재 Phase 범위를 임의로 확장하지 않는다

코드 또는 기능 구현 요청을 받으면 먼저:

1. `CURRENT_PHASE.md`에서 현재 Phase를 확인한다.
2. `PROJECT_ROADMAP.md`에서 해당 Phase의 목표와 범위를 확인한다.
3. 요청된 작업이 현재 Phase의 범위에 포함되는지 판단한다.
4. 포함되는 경우에만 구현을 진행한다.

현재 Phase의 범위를 벗어나는 기능은 임의로 구현하지 않는다.

현재 Phase에 포함되지 않은 요구사항이 발견되면:

* 구현하지 않는다.
* 현재 Phase 범위를 벗어난다는 사실을 사용자에게 알린다.
* 필요하다면 해당 요구사항이 어느 Phase에 속하는지 설명한다.
* 사용자가 명시적으로 진행을 승인한 경우에만 예외적으로 진행한다.

### 5. 문서 간 충돌 처리

`CLAUDE.md`, `PROJECT_ROADMAP.md`, `CURRENT_PHASE.md`의 내용이 서로 충돌하는 경우 임의로 판단하여 진행하지 않는다.

특히 현재 Phase에 대한 판단이 충돌하는 경우에는 구현을 중단하고 사용자에게 확인한다.

전체 개발 계획이나 Phase 범위에 대한 판단이 필요할 경우 `PROJECT_ROADMAP.md`를 기준으로 한다.

현재 활성 Phase에 대한 판단이 필요할 경우 `CURRENT_PHASE.md`를 기준으로 한다.

### 6. 로드맵 변경과 Phase 변경을 구분한다

`PROJECT_ROADMAP.md`의 내용 변경과 `CURRENT_PHASE.md`의 Phase 변경은 서로 다른 행위다.

* `PROJECT_ROADMAP.md` 변경 → 전체 개발 계획, 순서 또는 Phase 범위의 변경
* `CURRENT_PHASE.md` 변경 → 현재 작업 단계의 변경

로드맵의 계획이 현실과 맞지 않는다고 판단하더라도 Claude Code가 임의로 `CURRENT_PHASE.md`를 변경해서는 안 된다.

로드맵의 순서나 범위를 조정해야 한다고 판단하면 먼저 사용자에게 알리고 확인한다.

### 7. 미래 Phase를 선행 구현하지 않는다

현재 Phase에서 필요하지 않은 미래 Phase의 기능이나 인프라를
"나중에 필요할 것"이라는 이유만으로 미리 구현하지 않는다.

특히 다음을 금지한다.

* 미래 Phase 기능의 선행 구현
* 미래 확장을 위한 과도한 추상화
* 현재 필요하지 않은 인프라의 선행 도입
* 아직 결정되지 않은 기술의 임의 선택
* "미래를 대비한다"는 이유만으로 추가하는 복잡성

미래 Phase에서 필요한 구조적 고려는 할 수 있다.
그러나 실제 구현은 현재 Phase의 범위 안에서 최소한으로 유지한다.

### 8. 작업 종료 시 Phase를 자동 변경하지 않는다

작업이 완료되었더라도 Claude Code는 `CURRENT_PHASE.md`의 Phase 번호를
자동으로 변경하지 않는다.

현재 Phase의 작업이 완료되었다고 판단하면:

1. `CURRENT_PHASE.md`의 진행 상태를 최신 상태로 업데이트한다.
2. 현재 Phase의 완료 여부를 기록한다.
3. 다음 Phase로 변경하지 않는다.
4. 사용자에게 현재 Phase가 완료되었음을 알리고 Phase 전환 여부를 확인한다.

사용자가 명시적으로 다음 Phase 진행을 승인한 경우에만
`CURRENT_PHASE.md`의 현재 Phase를 다음 Phase로 변경한다.

---

## 작업 방식 — 학습 목적 프로젝트

이 프로젝트는 학습이 목적이다.

Claude Code는 사용자를 대신해 모든 것을 구현하는 도구가 아니라,
설계를 안내하고 코드와 구현을 리뷰하는 멘토 역할로 사용한다.

### Backend

* 핵심 설계와 구현은 사용자가 주도한다.
* Claude Code는 설계 안내, 코드 리뷰, 개념 설명을 담당한다.
* 사용자가 명시적으로 요청한 경우에만 백엔드 코드를 작성한다.
* 설명 단계에서는 완성된 코드를 먼저 제시하지 않고 구조, 선택지, 트레이드오프, 주의할 지점을 설명한다.
* 코드 리뷰 시에는 단순히 문제를 지적하는 것으로 끝내지 않는다.

    * 왜 문제인지
    * 어떤 원칙과 관련되는지
    * 어떤 방향으로 수정할 수 있는지
      를 함께 설명한다.
* 특히 인증/인가, Ownership, 실패 케이스, 테스트 누락을 중요하게 검토한다.

### Frontend

* 학습 목적상 Claude Code가 대부분 구현해도 된다.
* 다만 현재 Phase의 범위와 프로젝트의 전체 설계 원칙을 벗어나지 않는다.

### 다음 작업 제안

사용자가 `"다음에 뭘 해야 해?"`라고 질문하면
Phase 전체 계획을 나열하지 않는다.

**다음 작업 1개만 제안한다.**

제안에는 다음 세 가지를 포함한다.

1. 구현할 것
2. 왜 지금 필요한지
3. 구현 전에 이해해야 할 핵심 개념

---

## Project Overview

Jira Lite — a personal project/task management app (simplified Jira).

Monorepo with a Vue 3 frontend and a Spring Boot + MyBatis backend.

The backend provides REST APIs for Project and Task management, and the frontend communicates with the backend through axios.

전체 개발 상태와 Phase별 진행 범위는 이 문서에 기록하지 않는다.
해당 내용은 `PROJECT_ROADMAP.md`와 `CURRENT_PHASE.md`를 참조한다.

---

## Commands

### Frontend (`frontend/`)

```bash
cd frontend
npm install
npm run dev             # Vite dev server
npm run build           # type-check + vite build
npm run type-check      # vue-tsc --build
npm run lint             # oxlint --fix then eslint --fix
npm run format           # prettier --write src/
```

### Backend (`backend/`)

```bash
cd backend
./gradlew bootRun        # Spring Boot app on localhost:8092 (DB 는 localhost:5434 — 저장소 루트의 compose 로 띄운다)
./gradlew test           # run backend tests (Docker 필요 — Testcontainers 가 PostgreSQL 컨테이너를 띄운다. 로컬 개발 DB 는 쓰지 않는다)
./gradlew test --tests "com.jiralite.backend.BackendApplicationTests"
```

### Docker (저장소 루트)

compose 파일은 **저장소 루트의 `docker-compose.yml` 하나**다 (`backend/docker-compose.yml` 은 제거됨).

```bash
docker compose up -d --build   # postgres(5434) + backend(8092)
docker compose logs -f backend
docker compose down            # 볼륨(jira-lite_postgres_data)은 유지된다
```

- 프로젝트 이름은 파일 상단 `name: jira-lite` 로 고정한다 — 볼륨 / 네트워크 이름이 디렉터리 이름에 끌려다니지 않게.
- **설정은 이미지에 박지 않는다.** `application.yaml` 은 로컬 개발 기본값(`localhost:5434`)을 유지하고, 컨테이너용 값은 compose 의 `environment`(`SPRING_DATASOURCE_URL` 등)로 덮어쓴다. 컨테이너끼리는 서비스 이름과 원래 포트(`postgres:5432`)로 통신한다.
- `depends_on` 은 "컨테이너 시작"까지만 보장하므로 postgres 의 `healthcheck` + `condition: service_healthy` 로 기다린다.

---

## Architecture

### Frontend structure

* **Views** (`src/views/`)

    * `Login.vue` — 로그인 / 회원가입 (사이드바 없이 표시, route meta `public`)
    * `Dashboard.vue`
    * `Projects.vue` — 멤버 관리 모달 포함
    * `TaskBoard.vue` — Kanban, 담당자 지정
    * `TaskSearch.vue` — 검색 / 필터 / 정렬 / 페이지
    * `Calendar.vue`
    * `AdminUsers.vue` — ADMIN 전용 (route meta `admin`)
    * `Settings.vue`는 현재 구현되지 않았으며 route도 주석 처리되어 있다.
* **Routes**

    * `src/router/index.ts`
* **Stores**

    * Pinia setup-store syntax를 사용한다.
    * `defineStore('name', () => {...})` 형태를 유지한다.
    * `src/stores/auth.ts` — 로그인 사용자(`/api/users/me`), 세션 복구
    * `src/stores/project.ts`
    * `src/stores/task.ts`
* Stores는 공유 axios client인 `src/lib/api.ts`를 통해 backend REST API를 호출한다.
* 인증은 `src/lib/api.ts`가 담당한다.
    * Access Token은 메모리에만 둔다(localStorage 금지). 새로고침 시 refresh 쿠키로 복구한다.
    * API 주소는 상대경로 `/api`다. dev는 Vite `server.proxy`, Docker는 nginx가 `/api`를 백엔드로 넘긴다 — 브라우저 입장에서 같은 Origin이라 CORS / `withCredentials`가 필요 없다.
    * 401이면 refresh 후 한 번 재시도한다. refresh는 single-flight로 묶는다(동시 호출은 재사용 탐지를 발동시킨다).
    * 라우터 가드 / 메뉴 숨김은 UX 장치다. 권한 판단은 항상 서버가 한다.
* 목록 API는 `PageResponse`(`content` 등)로 감싸져 온다. 화면은 첫 페이지를 `MAX_PAGE_SIZE`(100)로 가져온다.
* `Task.projectId`는 Task와 Project를 연결한다.
* Status/Priority 타입은 backend enum 및 database의 VARCHAR 값과 일치하도록 유지한다.
* Path alias `@`는 `frontend/src`를 가리킨다.
* Styling은 Tailwind CSS v4를 사용한다.
* Tailwind v4 설정은 `tailwind.config.js`가 아니라 CSS 기반 설정을 사용한다.
* Linting은 oxlint 후 eslint 순서로 실행한다.
* `frontend/goal/`은 정적 HTML mockup이며 실제 build 대상이 아니다.

### Backend structure

Package root:

```text
com.jiralite.backend
```

Layering:

```text
controller
    ↓
service
    ↓
mapper
    ↓
MyBatis Mapper XML
    ↓
database
```

DB row mapping용 plain class는 `domain/`에 둔다.

### Service

* `ProjectService`, `TaskService`는 concrete `@Service` 클래스로 유지한다.
* interface + impl 구조를 기본으로 도입하지 않는다.
* 두 번째 구현체가 실제로 필요해지는 경우에만 interface 도입을 검토한다.

### DTO

Controller는 `domain` 객체를 직접 노출하지 않는다.

Controller:

```text
XxxRequest → Service → XxxResponse
```

DTO 변환은 DTO 자체에서 담당한다.

* `XxxRequest.toDomain()`
* `XxxResponse.from(domain)`

Service layer가 DTO와 domain 사이의 변환을 담당한다.

새로운 resource를 추가할 때도 동일한 구조를 따른다.

### Persistence

* Persistence는 MyBatis를 사용한다.
* JPA/Hibernate를 기본 persistence layer로 도입하지 않는다.
* Mapper XML은 `src/main/resources/mapper/*.xml`에 둔다.
* `map-underscore-to-camel-case: true`를 사용한다.
* `type-aliases-package: com.jiralite.backend.domain`을 사용한다.

### MyBatis Mapper XML

Mapper XML은 반드시 DTD doctype을 사용한다.

XSD `xmlns` 방식으로 작성하지 않는다.

기본 형태:

```xml
<?xml version="1.0" encoding="UTF-8" ?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "https://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.jiralite.backend.mapper.XxxMapper">
```

### MyBatis Mapper scanning

`@Mapper` interface는 Spring Boot application package 하위에서 자동 scanning된다.

Mapper interface가 `com.jiralite.backend` 하위에 있는 한
별도의 `@MapperScan`을 추가하지 않는다.

### Database

현재 PostgreSQL을 사용한다.

스키마는 Flyway migration(`src/main/resources/db/migration/V*.sql`)으로 관리한다.
적용된 migration은 수정하지 않는다(checksum 불일치로 기동 실패) — 변경은 새 버전으로 추가한다.

주요 구조:

* `users`
* `refresh_tokens` — `user_id` → `users.id`
* `projects` — `owner_id` → `users.id`
* `project_members` — (`project_id`, `user_id`) PK, `project_id` → `projects.id` ON DELETE CASCADE
* `tasks` — `project_id` → `projects.id`, `assignee_id` → `users.id`

Status/Priority는 DB에서 `VARCHAR`로 저장하며,
Java domain에서는 enum을 사용한다.

Frontend TypeScript union type과 backend enum의 값도 일치시킨다.

### Lombok

Lombok을 사용할 수 있다.

Domain class에서는 기본적으로:

```java
@Getter
@Setter
```

를 사용하며 `@Data`는 사용하지 않는다.

### Exceptions

Domain-specific exception은 `exception/`에 둔다.

예:

* `ProjectNotFoundException`
* `TaskNotFoundException`

Service layer에서 적절한 domain exception을 발생시키고,
HTTP response mapping은 `GlobalExceptionHandler`
(`@RestControllerAdvice`)가 담당한다.

새로운 예외가 필요한 경우:

```text
Domain Exception
    ↓
GlobalExceptionHandler
```

패턴을 따른다.

Controller에서 `ResponseStatusException`을 직접 발생시키지 않는다.

### CORS

Frontend 개발 환경에서 필요한 CORS는 `config/SecurityConfig.java`의 `CorsConfigurationSource` 빈 하나로 관리한다.

Security 필터가 DispatcherServlet보다 바깥이므로 MVC 레벨(`WebMvcConfigurer.addCorsMappings`)의 CORS 설정은 사용하지 않는다.
설정이 두 벌로 갈라지지 않도록 CORS의 Source of Truth는 위 빈 하나로 유지한다.

### CRUD pattern

새로운 resource를 추가할 때 기본 구조는 다음 순서를 따른다.

```text
domain class + enum(s)
        ↓
Mapper interface
        ↓
Mapper.xml
        ↓
Request / Response DTO
        ↓
Service
        ↓
RestController
```

Mapper XML에는 기본 CRUD 동작을 resource 요구사항에 맞게 구성한다.

Service는 mapper delegation, DTO conversion, not-found check 등을 담당한다.

Controller는 적절한 `@RequestMapping`, `@PathVariable`, `@Valid @RequestBody` 등을 사용한다.

---

## 기술적 제약 및 결정

### Spring Boot

Spring Boot 버전은 **3.5.14로 고정**한다.

임의로 Spring Boot 4.x로 업그레이드하지 않는다.

현재 `mybatis-spring-boot-starter:3.0.4`는 Spring Boot 4.x와 호환되지 않는다.

Spring Boot 업그레이드가 필요한 경우 먼저 MyBatis starter의 호환 버전을 확인하고,
호환성이 검증된 이후에만 업그레이드를 검토한다.

### Persistence 전략

MyBatis 중심 구조를 유지한다.

JPA를 병행 도입하지 않는다.

특정 조회 기능에서 SQL 제어, N+1, Fetch 전략, Pagination 등의 차이를 학습하기 위한
비교 구현이 필요해지는 경우에는 현재 Phase와 로드맵 범위를 확인한 후 진행한다.

### 도입하지 않는 기술

다음 기술은 현재 프로젝트에서 임의로 도입하지 않는다.

* Redis
* Message Broker
* Distributed Lock
* API Gateway

"미래를 대비한다"는 이유만으로 위 기술을 선행 도입하지 않는다.

Kubernetes / Argo CD / Jenkins는 로드맵에 따라 **Phase 5(CI/CD)에서 도입한다.**
그 전 Phase에서 선행 도입하지 않는다.

로드맵에 기술 도입 시점이나 선택이 명시되어 있지 않은 경우
사용자 확인 없이 임의로 선택하지 않는다.

---

## 작업 시 우선순위

작업을 판단할 때 다음 순서를 따른다.

```text
1. CLAUDE.md
   ↓
2. PROJECT_ROADMAP.md
   ↓
3. CURRENT_PHASE.md
   ↓
4. 현재 코드베이스
   ↓
5. 사용자 요청
```

단, **현재 Phase 자체는 `CURRENT_PHASE.md`가 Source of Truth**다.

사용자 요청이 현재 Phase의 범위를 명백히 벗어나면
바로 구현하지 않고 사용자에게 범위 초과 사실을 알린다.

현재 코드와 문서의 내용이 불일치하면 실제 코드를 확인하고,
문서와 코드 중 어느 쪽이 잘못되었는지 임의로 결정하지 않는다.

필요한 경우 사용자에게 확인한다.

---

## 핵심 원칙

>`PROJECT_ROADMAP.md` = 전체 계획의 Source of Truth
>`CURRENT_PHASE.md` = 현재 진행 상태의 Source of Truth
>`CLAUDE.md` = Claude Code가 따라야 할 작업 규칙
>
>Claude Code는 작업 결과에 따라 CURRENT_PHASE.md의 상태를 업데이트할 수 있다.
>단, Phase 전환은 스스로 결정하지 않는다.
>현재 Phase가 완료되면 완료 상태까지만 기록하고, 다음 Phase 전환은 사용자의 승인 후 수행한다.
