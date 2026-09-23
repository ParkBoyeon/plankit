# Current Phase

현재 개발 상태를 관리하는 문서다. 개발이 진행되면 이 문서를 갱신한다.

장기적인 방향과 설계 원칙은 `PROJECT_ROADMAP.md`에 있다. 두 문서의 역할은 다음과 같이 나뉜다.

```text
PROJECT_ROADMAP.md   장기적인 개발 방향 / 설계 원칙 / 전체 로드맵
                     현재 상태와 무관하게 유지된다

CURRENT_PHASE.md     현재 프로젝트 / Part / Phase / 완료 / 남은 작업
                     개발 진행에 따라 계속 변경된다
```

## 현재 위치

```text
현재 프로젝트:
Jira Lite

현재 Part:
Part A — 핵심 Backend

현재 Phase:
Phase 5 — CI/CD (Jenkins / Kubernetes / Argo CD)

이전 Phase:
Phase 4 — Pagination / Test / Docker (완료, 2026-09-23 전환)
Phase 3 — Task 핵심 CRUD / Search / Filter / Sort (완료, 2026-09-22 전환)
Phase 2 — 인증 / 인가 (완료, 2026-09-22 전환)
Phase 1 — Backend 기반 (완료, 2026-08-14 전환)
```

**2026-09-23 Phase 4 → Phase 5 전환 (사용자 승인).** Part A 의 마지막 Phase다.

## 현재 목표

> Push 한 번으로 build → test → 이미지 → manifest 갱신까지 자동으로 이어지고, Argo CD 가 그 manifest 를 Kubernetes 에 sync 해서 배포가 끝나게 한다. **배포 상태는 항상 Git 에서 확인할 수 있어야 한다.**

(`PROJECT_ROADMAP.md` §4-A Phase 5)

```text
Git Push → Jenkins (build / test / image push / manifest commit)
                                 ↓
                         Git Repository (manifest)
                                 ↓
                         Argo CD (감지 → sync)
                                 ↓
                         Kubernetes → Smoke Test
```

**CI 와 CD 를 분리한다. Jenkins 가 클러스터에 직접 `kubectl apply` 하지 않는다.**

## 먼저 정해야 할 것 (로드맵이 "도달하기 전에 확정하지 않는다" 로 미뤄둔 항목)

이 Phase 의 첫 작업은 구현이 아니라 아래 5개의 결정이다. 각각 선택 이유를 ADR 로 남긴다.

```text
1. 로컬 클러스터 종류        kind                              ✅ ADR 0001 (2026-09-23)
2. 이미지 레지스트리         로컬 레지스트리 컨테이너 :5000      ✅ ADR 0001 (2026-09-23, 나중에 GHCR 로 교체 검토)
3. 매니페스트 관리 도구      Kustomize                         ✅ ADR 0002 (2026-09-23, Helm 은 비교 학습만)
4. Jenkins 실행 위치와 Testcontainers 를 위한 Docker 실행 방식   ⏳ 미정
5. manifest 를 애플리케이션 저장소에 둘지 별도 저장소로 둘지     ⏳ 미정
```

ADR 은 `dev-docs/adr/` 에 둔다 (로드맵이 레지스트리 / Helm·Kustomize / Broker 선택 등에서 ADR 을 반복 요구한다).

## 남은 작업

```text
0. 위 5개 결정 + ADR                                           🔄 1·2 완료, 3~5 미정
  ↓
1. Kubernetes — Deployment / Service / ConfigMap / Secret / Probe  ⏳
  ↓
2. Argo CD — Application 등록, Sync / Self-Heal / Drift 감지       ⏳
  ↓
3. Jenkins — Jenkinsfile (build / test / image push / manifest commit)  ⏳
  ↓
4. 검증 — PR 검증, 무개입 배포, Drift 되돌림, Git revert 롤백, Pod 강제 종료 복구  ⏳
```

**이 Phase 에서 하지 않는 것** (§3.6 — 서비스가 여러 개가 된 뒤의 범위)

```text
HPA / 다중 서비스 Ingress 라우팅 / Resource Limit 튜닝
```

로컬 개발 환경은 계속 Docker Compose 로 띄운다(Phase 4). Kubernetes 는 배포 대상이다.

## Phase 5 기록

### 완료 — 0-1. 클러스터 / 레지스트리 결정과 구축 (2026-09-23)

결정과 근거는 **ADR 0001** (`dev-docs/adr/0001-local-k8s-cluster.md`). 요지는 "무엇이 가장 쉬운가" 가 아니라 **"레지스트리를 건너뛰는 편한 길을 얼마나 차단하는가"** 로 골랐다는 것이다 — Docker Desktop 내장 Kubernetes 는 Docker 데몬을 공유해서 Jenkins 의 push 가 실패해도 Pod 가 뜬다. 조용히 성공하는 것이 문제다.

- kind v0.33.0 (winget). 노드 이미지 v1.37.0, 노드 1개
- `k8s/kind-cluster.yaml` — extraPortMappings 30080 → 호스트 8080, containerd `config_path`
- `k8s/kind-up.sh` — 레지스트리 기동 / 클러스터 생성 / hosts.toml / 네트워크 연결 / ConfigMap 을 전부 담았다. **클러스터를 자주 재생성할 것이므로**(Drift / Self-Heal / Rollback 검증) 손으로 하는 단계를 남기지 않는다

**검증 (2026-09-23)**

```text
kubectl get nodes                 jira-lite-control-plane Ready (v1.37.0), context kind-jira-lite
레지스트리 경유 확인
  push localhost:5000/registry-check:v1 → 레지스트리 카탈로그에 실제로 존재
  로컬 Docker 에서 그 이미지를 삭제한 뒤 Pod 기동
  → 이벤트 "Pulling image localhost:5000/..." / "Successfully pulled" ← 편한 길이 막혔다는 증거
extraPortMappings                 NodePort 30080 서비스 → curl localhost:8080 200 (nginx)
Compose 와 공존                    3000 / 8092 / 5434 (Compose)와 8080 (kind)이 동시에 살아 있다
```

**검증 후 정리** — 테스트 Pod / Service 는 삭제했다. 레지스트리의 `registry-check:v1` 은 남아 있다(registry:2 는 기본적으로 삭제 API 가 비활성이라 404). 다음 이미지를 넣을 때 함께 정리한다.

추가 작업 — 프론트 인증 / 미적용 기능 화면 (2026-09-22, 사용자 요청, Claude Code 구현) ✅ — 아래 "프론트 — 로그인과 백엔드 기능 화면" 참조.

## Phase 4 기록

### 진행 중 — 3. Docker (2026-09-22)

**결정 — A안: nginx 가 `/api` 를 backend 로 프록시 (사용자 결정)**

브라우저 입장에서 화면과 API 가 같은 Origin 이 되게 한다. 대안(B: Origin 분리 유지)은 환경마다 CORS 허용 Origin 이 늘고 쿠키가 `withCredentials` + CORS 에 계속 의존한다. A 는 Phase 5 의 Kubernetes Ingress(`/` 와 `/api` 를 한 도메인에서 라우팅)와 같은 모양이다.

- **HTTPS / 로컬 인증서는 이번에 하지 않는다 (사용자 결정, 나중에 검토).** 로컬 CA(mkcert 등)는 서버 없이 만들 수 있지만, 컨테이너 네트워크의 `localhost` 문제와는 층이 달라 해결하지 않는다. `http://localhost` 는 브라우저가 secure context 로 취급해 `Secure` 쿠키도 막히지 않는다. 한다면 TLS 는 nginx 에서만 끝낸다(Phase 5 Ingress 와 같은 모양)

**완료 — 프론트 쪽 준비 (Claude Code)**

- `lib/api.ts` — `BASE_URL` 을 `http://localhost:8092/api` → 상대경로 `/api`. `withCredentials` 제거(같은 Origin). Vite 환경변수로 주소를 넣지 않은 이유: 빌드 시점에 박혀 환경마다 이미지를 다시 빌드해야 한다
- `vite.config.ts` — dev 용 `server.proxy` `/api` → `http://localhost:8092`. dev 도 Docker 와 같은 구조가 된다
- 검증 (dev, curl 로 5173 경유): 회원가입 / 로그인(`Set-Cookie ... Path=/api/auth; HttpOnly; SameSite=Lax`) / 쿠키로 refresh 200 / `/me` / Project 생성 200, type-check 통과

**발견 — 프록시를 거쳐도 백엔드는 CORS 요청으로 본다**

Vite 프록시 경유 요청에 `Access-Control-Allow-Origin: http://localhost:5173` 이 붙었고, 같은 경로에 `Origin: http://localhost:3000` 을 주면 **403** 이었다. 브라우저는 같은 Origin 이라 생각하지만 백엔드가 받은 Host 는 Origin 과 다르다 → Spring 이 CORS 요청으로 판단해 허용 목록(`SecurityConfig`, 5173 만)과 대조한다. dev 는 5173 이 목록에 있어서 통과할 뿐이다.

→ **nginx 에서 같은 일이 생긴다.** nginx 포트(예: 80)는 허용 목록에 없으므로, 그대로 두면 브라우저의 POST 등이 403 이 된다. 해결 방향은 둘 — (1) nginx 가 원래 Host 를 넘겨 백엔드가 같은 Origin 으로 보게 한다, (2) 허용 Origin 에 추가한다. (1) 이 A 안의 취지(CORS 불필요)에 맞는다. 사용자가 nginx 설정에서 결정·검증한다.

**남은 것 (사용자)**

```text
Step 1  backend/Dockerfile + .dockerignore                                 ✅ (Claude Code, 사용자 요청)
Step 2~5 는 아래 "Step 1 기록" 뒤에 이어진다
Step 1 기록 (2026-09-22)
  - multi-stage: eclipse-temurin:21-jdk 에서 bootJar → 21-jre 에 jar 만. 테스트 제외(사용자 결정 — Testcontainers 는 docker build 안에서 못 돈다, CI 에서 따로)
  - Gradle 캐시는 BuildKit cache mount(/root/.gradle). 설정 파일 → src 순서로 COPY. non-root 사용자(app)로 실행
  - 검증: 첫 빌드 63초, 런타임 단계만 바꾼 재빌드 6초(빌드 단계 전부 CACHED). 이미지 522MB
    host.docker.internal:5434 개발 DB 에 붙여 기동 → Flyway "Successfully validated 7 migrations", 로그인 200 + refresh 쿠키
  - 발견 → 수정: 컨테이너 기본 시간대가 UTC 라 같은 DB 에 로컬(KST)과 9시간 어긋난 시각이 섞였다
    (refresh_tokens 133·134 = 17:30 로컬, 135 = 08:42 컨테이너). 컬럼이 TIMESTAMP(타임존 없음) + NOW() 가 세션 시간대를 따르고,
    JDBC 드라이버가 세션 시간대를 JVM 시간대로 맞추기 때문. ENV TZ=Asia/Seoul 로 로컬과 맞춤 → 136 = 17:42 확인
    근본 해결(TIMESTAMPTZ 전환)은 새 마이그레이션 + 백엔드 결정이라 이번 범위에 넣지 않았다
Step 2  루트 compose — postgres healthcheck + backend depends_on + 환경변수   ✅ (Claude Code, 사용자 요청)
Step 2 기록은 아래 "Step 2 기록" 참조
Step 3  frontend/Dockerfile + nginx (history mode → try_files)              ✅ (Claude Code, 사용자 요청)
Step 3 기록은 아래 "Step 3 기록" 참조
Step 4  nginx /api 프록시 + 위 CORS / Host 문제                              ✅ (Claude Code, 사용자 요청)
Step 4 기록은 아래 "Step 4 기록" 참조
Step 5  로컬 서버 전부 끄고 docker compose up --build → 로그인 / 새로고침 / 재기동 후 데이터 유지  ✅ (Claude Code, 사용자 요청)
Step 5 기록은 아래 "Step 5 기록" 참조
```

**3. Docker 완료 (2026-09-23).** Step 1~5 전부 끝났다. → 아래 "완료 판단 — Phase 4" 참조.

### 완료 — 3. Docker Step 2 — 루트 compose (2026-09-23)

`backend/docker-compose.yml`(postgres 하나) → 루트 `docker-compose.yml`(postgres + backend). `docker compose up` 한 번으로 DB 와 백엔드가 뜨고, 백엔드가 **컨테이너 네트워크 안의** DB 에 붙는다. Step 1 의 `host.docker.internal:5434`(호스트 개발 DB) 배선은 임시였고 이것이 정식 배선이다.

**결정 — 볼륨은 A안: 새 빈 볼륨으로 시작 (사용자 결정)**

compose 는 볼륨 실제 이름 앞에 프로젝트 이름을 붙인다. 위치를 옮기면 `backend_postgres_data` → `jira-lite_postgres_data` 로 **빈 DB 가 된다.** 기존 볼륨을 이름으로 끌어다 쓰는 대신(B안) 새로 시작하기로 했다 — 개발 DB 에는 E2E 테스트 계정 찌꺼기만 있고, **Flyway 가 빈 DB 에 V1~V7 을 처음부터 적용하는 것을 보는 것 자체가 검증**이기 때문이다. 기존 볼륨은 지우지 않고 남겼다(46 users 확인).

- **`name: jira-lite` 를 파일 상단에 명시했다.** 안 적으면 프로젝트 이름 = compose 파일이 있는 디렉터리 이름이라, 볼륨 / 네트워크 이름이 폴더 이름에 끌려다닌다. `backend_postgres_data` 가 그렇게 생긴 이름이다
- **`container_name: jira-lite-db` 를 뺐다.** 전역 고정 이름이라 이전 프로젝트의 동명 컨테이너(Exited 로 남아 있었다)와 충돌한다. 빼면 프로젝트 접두사가 붙어(`jira-lite-postgres-1`) 충돌이 사라진다

**설정은 이미지에 박지 않고 환경변수로 주입한다**

사용자가 `application.yaml` 의 datasource url 을 `postgres:5432` 로 바꿔 두었던 것을 **되돌렸다.** `postgres` 는 컨테이너 안에서만 풀리는 이름이라 그 상태로는 로컬 `bootRun` 이 죽고, yaml 을 Docker 기준으로 바꾸면 로컬 개발마다 yaml 을 임시 수정하게 되어 커밋에 섞인다. **yaml = 로컬 개발 기본값, compose = 그 위에 덮어쓰기**로 갈랐다 — Spring 은 환경변수가 yaml 보다 우선하고 `SPRING_DATASOURCE_URL` ↔ `spring.datasource.url` 로 대응하므로 이미지 재빌드 없이 환경만 바뀐다. 프론트에서 "Vite 환경변수는 빌드 시점에 박힌다"며 상대경로를 택한 것과 같은 판단이다. Phase 5 의 ConfigMap 이 할 일이기도 하다.

- 컨테이너끼리는 **5432** 를 쓴다. `ports: "5434:5432"` 는 호스트에서 psql / DBeaver 로 볼 때의 매핑일 뿐이다
- 비밀값(`password123` / `JWT_SECRET`)의 `.env` 분리는 하지 않았다 — 이미 저장소에 평문으로 있고, 반쯤 빼면 어디에 뭐가 있는지만 흐려진다. **Phase 5 Secret 에서 한 번에 정리한다**

**`depends_on` 은 "준비됨" 을 보장하지 않는다**

`depends_on` 만 쓰면 compose 는 **컨테이너가 시작됐다**는 것만 보고 backend 를 띄운다. postgres 는 첫 기동에서 DB 를 초기화하며 내부적으로 한 번 올렸다 내리므로, 그 틈에 붙으면 Flyway 가 연결 실패로 죽는다. postgres 에 healthcheck(`pg_isready`, `start_period: 10s`)를 달고 backend 는 `condition: service_healthy` 로 기다린다.

단 이건 **기동 순서로 끝나는 문제가 아니다.** DB 는 운영 중에도 끊긴다. healthcheck 는 첫 기동의 흔한 실패를 줄이는 장치이고 진짜 방어선은 죽었을 때 다시 뜨는 것이라, backend 에 `restart: unless-stopped` 를 뒀다. Phase 5 의 Readiness / Liveness Probe 가 같은 얘기다.

- backend `ports: 8092` 는 열어 뒀다. Step 4 에서 nginx 가 `/api` 를 프록시하면 불필요해지므로 **그때 닫을지 다시 판단한다**

**검증 (2026-09-23, 9항목 전부 통과)**

```text
기동        postgres (healthy) → backend 순서로 뜸 (compose 출력에 Waiting → Healthy)
Flyway      "<< Empty Schema >>" → v1~v7 "Successfully applied 7 migrations"   ← A안 확정
연결 대상    Database: jdbc:postgresql://postgres:5432/jira-lite               ← 환경변수 적용됨
실제 요청    회원가입 id=1(빈 DB 확인) / 로그인 200 + Set-Cookie(Path=/api/auth; HttpOnly; SameSite=Lax)
            /me 200 / refresh 200 / Project 생성 200 + 목록 PageResponse
지속성       down && up 후 같은 계정 로그인 200, Flyway 는 "validated"(재적용 없음)
순서 의존성   down / up 3회 반복 — 매번 로그인 200(4~6초), backend RestartCount=0
로컬 회귀    ./gradlew bootRun 이 여전히 localhost:5434 개발 DB 로 기동 (yaml 되돌림 확인)
기존 볼륨    backend_postgres_data 그대로 — users 46행, flyway_schema_history v7
```

검증 중 `curl` 회원가입이 400 이었는데 **앱 문제가 아니었다** — Git Bash(Windows)가 한글 이름을 CP949 로 보냈고 백엔드 로그에 `JSON parse error: Invalid UTF-8 start byte 0xb5` 가 남았다. ASCII 이름으로 통과했다.

### 완료 — 3. Docker Step 3 — frontend 이미지 + nginx (2026-09-23)

`frontend/Dockerfile` + `frontend/nginx.conf` + `.dockerignore`, compose 에 frontend 서비스(`3000:80`). **이 Step 의 범위는 정적 파일 서빙까지다** — `/api` 프록시는 Step 4 다. 한 번에 합치지 않은 이유는 문제가 생겼을 때 원인이 빌드인지 프록시인지 분리하기 위해서다.

**빌드 이미지와 실행 이미지를 나눈다 (Step 1 의 JDK → JRE 와 같은 구조)**

```text
1단계 node:24-alpine   npm ci → npm run build-only   결과물: dist/
2단계 nginx:alpine     dist/ 만 복사                  node_modules / 소스는 안 들어감
```

프론트는 백엔드보다 이 차이가 크다 — **런타임에 Node 가 아예 필요 없다.** Vue 는 브라우저에서 돌고 서버가 할 일은 파일을 내려주는 것뿐이다. 최종 이미지 **93.9MB** (backend 522MB).

- `npm install` 이 아니라 **`npm ci`** — lock 파일 그대로 설치하고 `package.json` 과 어긋나면 조용히 맞추는 대신 실패한다. 이미지는 재현 가능해야 한다
- **type-check 는 이미지 빌드에서 돌리지 않는다** (사용자 결정). Step 1 에서 테스트를 뺀 것과 같은 판단 — 이미지 빌드는 검증 단계가 아니다. Phase 5 CI 에서 `npm run type-check` 를 별도 stage 로 넣는다
- 호스트 포트는 **3000** (사용자 결정) — 윈도우에서 80 은 다른 프로세스가 잡고 있는 경우가 잦고 이 단계에서 그걸 디버깅할 이유가 없다

**실패 → 원인 — `npm ci` 가 ERESOLVE 로 죽었다**

`eslint-plugin-oxlint@1.73` 의 peer 가 `oxlint@~1.73` 인데 설치된 것은 `1.74` 라 peer 충돌이 났다. 로컬에서 되는 이유는 **저장소에 커밋된 `frontend/.npmrc` 에 `legacy-peer-deps=true`** 가 있어서고, lock 파일도 그 설정으로 만들어졌다. Dockerfile 이 `.npmrc` 를 `COPY . .` 로 **`npm ci` 이후에** 복사하고 있었다 → 의존성 파일과 함께 앞으로 옮겨 해결.

> 레이어 캐시를 위해 의존성 파일을 먼저 COPY 하는 최적화가, **설치 동작을 바꾸는 설정 파일을 뒤로 밀어** 생긴 실패다. `.npmrc` / `.yarnrc` 류는 lock 파일과 한 묶음으로 다뤄야 한다.

**nginx 설정의 두 가지**

- **SPA history mode → `try_files $uri $uri/ /index.html`.** `createWebHistory` 는 주소만 바꾸고 서버에 요청을 보내지 않지만, `/projects` 를 직접 입력하거나 새로고침하면 진짜 요청이 온다. 디스크에는 그런 파일이 없어 그대로 두면 404 다. dev 서버는 이걸 자동으로 해줬다(Phase 4 검증의 "새로고침 → 로그인 유지" 가 통과한 이유)
- **캐시 헤더를 갈랐다.** `assets/*` 는 Vite 가 내용 해시를 파일명에 박으므로 파일명이 곧 버전이다 → 1년 `immutable`. `index.html` 은 **캐시하면 안 된다** — 캐시된 index.html 이 배포로 사라진 옛 JS 를 가리켜 빈 화면 + 404 가 되고 새로고침으로도 잘 낫지 않는다
  - 처음에 `expires 1y` 와 `add_header Cache-Control` 을 같이 써서 **Cache-Control 이 두 줄 나갔다.** `add_header` 하나로 정리

**검증 (2026-09-23)**

```text
이미지        jira-lite-frontend 93.9MB (node_modules 미포함 확인)
/             200, Content-Type: text/html, Cache-Control: no-cache
/projects     200 + text/html  ← 404 가 아니다. 이 Step 의 핵심
/zzz          200 + text/html  (SPA 에서는 정상 — 라우팅은 브라우저가 한다)
/assets/*.js  200, Cache-Control: public, max-age=31536000, immutable (한 줄)
```

**예정된 실패 — Step 4 가 필요한 이유 (확인함)**

```text
POST :3000/api/auth/login  → 405            (static 파일에 POST 라 nginx 가 거절)
GET  :3000/api/users/me    → 200 text/html  ← 더 나쁘다
POST :8092/api/auth/login  → 200            (backend 직접 호출은 정상)
```

**GET 이 404 가 아니라 200 + HTML 인 것이 중요하다.** `try_files` 가 `/api/...` 까지 삼켜 index.html 을 돌려주므로, axios 는 JSON 대신 HTML 을 받고 파싱 단계에서 엉뚱하게 터진다. Step 4 에서 `/api` 를 `try_files` 보다 **먼저** 잡아 백엔드로 넘겨야 한다.

**이번에 하지 않은 것** — 브라우저 확인. 로그인이 Step 4 전까지 동작하지 않아 지금 브라우저로 볼 수 있는 것은 로그인 화면 렌더링뿐이다. 실제 브라우저 검증은 의미가 생기는 Step 4 / 5 에서 한다(현재 이 환경에 Playwright 가 설치돼 있지 않다).

### 완료 — 3. Docker Step 4 — nginx /api 프록시 (2026-09-23)

`frontend/nginx.conf` 에 `location /api/` 하나 추가. 위 "발견 — 프록시를 거쳐도 백엔드는 CORS 요청으로 본다" 에서 남겨둔 문제를 해결했다.

**메커니즘 — 백엔드는 자기 포트가 아니라 받은 `Host` 헤더로 Origin 을 판단한다**

Spring 이 "CORS 요청이다" 로 보는 기준은 `Origin` 헤더가 있고 그 값이 **요청의 scheme://host:port** 와 다를 때인데, 이 host:port 는 백엔드가 받은 `Host` 헤더에서 나온다(Tomcat 의 `getServerName()` / `getServerPort()`). 백엔드는 자기가 8092 에서 듣고 있다는 사실이 아니라 요청에 적힌 Host 를 본다.

```text
nginx 가 보내는 Host        백엔드가 보는 것                       결과
(proxy_pass 기본)
backend:8092              Origin localhost:3000 ≠ backend:8092   CORS → 허용 목록에 없음 → 403
$host  = localhost        Origin localhost:3000 ≠ localhost:80   여전히 CORS → 403
$http_host = localhost:3000  Origin 과 정확히 일치                CORS 아님 → 통과
```

**`$host` 가 아니라 `$http_host` 인 것이 이 Step 의 핵심이다.** `$host` 는 포트가 빠지는데 **포트가 다르면 다른 Origin** 이므로 `localhost:3000` 과 `localhost:80` 은 남남이고, 그러면 고친 것이 없다.

A 안의 취지대로 **CORS 를 허용해서 뚫은 것이 아니라 CORS 상황 자체를 만들지 않았다.** 허용 목록에 3000 을 추가하는 길은 환경이 늘 때마다 목록이 늘고 Phase 5 Ingress 에서 같은 문제를 다시 만든다.

- **`proxy_pass` 끝에 경로를 붙이지 않았다.** `http://backend:8092` 는 원래 경로를 그대로 넘기지만, `http://backend:8092/` 처럼 슬래시를 붙이면 `/api` 가 잘려 백엔드가 `/auth/login` 을 받고 404 가 난다
- **location 은 파일 순서가 아니라 가장 긴 prefix 가 이긴다.** `/api/` 가 `/` 보다 길어서 `try_files` 에 삼켜지지 않는다 (순서 문제가 아니라 구체성 문제)
- **`X-Forwarded-*` 는 넣지 않았다** — 지금 그것을 읽는 코드가 없다(백엔드는 절대 URL 을 만들지도, 클라이언트 IP 를 로그에 쓰지도 않는다). 로드맵 §7 에 따라 HTTPS 를 nginx 에서 끝내거나 접속 IP 를 남길 때 넣는다
- **backend 의 `ports: 8092` 는 열어 둔다** (사용자 결정, Step 2 에서 미뤄둔 판단). Swagger UI 와 curl 직접 검증에 쓴다. 대신 이 Step 의 검증은 **`:3000` 경유로만** 했다. Phase 5 에서 Ingress 만 노출하게 되면 자연스럽게 정리된다

**검증 (2026-09-23)**

고치기 전 상태를 먼저 증거로 남겼다 — `Origin: http://localhost:3000` 을 붙여 `:8092` 로 직접 보내면(= Host 가 Origin 과 다른, 프록시 기본 동작과 같은 상황) **403**, Origin 없이 보내면 200, 허용 목록에 있는 `5173` Origin 이면 200 + `Access-Control-Allow-Origin`.

```text
프록시 경유 로그인    200 이고 응답에 Access-Control-Allow-Origin 이 "없다"   ← 이 Step 의 결론
                    (Vary: Access-Control-Request-* 는 Spring CORS 필터가 항상 붙인다. 판단 기준은 ACAO 부재)
전체 흐름 (:3000)    signup 201 / login 200 + Set-Cookie(Path=/api/auth; HttpOnly; SameSite=Lax)
                    /me 200 / Project 생성 200 / refresh 200 / logout 200
경로 보존            백엔드 로그에 POST /api/auth/login, POST /api/projects … 그대로 (프록시가 /api 를 안 잘랐다)
history mode 회귀    /projects 여전히 200 text/html
Step 3 함정 해소     GET /api/users/me → HTML 이 아니라 application/json 401
```

**예상했던 한계가 재현되지 않았다 (기록)**

`proxy_pass` 에 리터럴 호스트명을 쓰면 nginx 가 기동 시점에 DNS 를 한 번 풀기 때문에 backend 가 없으면 `host not found in upstream` 으로 nginx 자체가 안 뜰 것으로 예상하고 확인했는데, **backend 컨테이너를 `stop` 한 경우에도 `rm` 으로 제거한 경우에도 nginx 는 정상 기동했다.** 예상이 빗나갔으므로 한계로 기록하지 않는다(`resolver` + 변수 `proxy_pass` 로 바꿀 이유가 지금은 없다). 확인한 것은 여기까지이고 왜 해석에 성공하는지는 파고들지 않았다.

upstream 이 살아 있지 않을 때 **요청이 502 가 되는 것**은 별개로 확인했다 — 프록시 첫 테스트에서 backend 가 기동 중일 때 502 를 받았고, 기동 완료 후 200 이 됐다.

### 완료 — 3. Docker Step 5 — 전체 환경 브라우저 검증 (2026-09-23)

Step 1~4 는 curl 로만 확인했다. **HttpOnly 쿠키의 저장 / 전송, 새로고침 후 세션 복구, 라우터 가드, JS 예외 / CORS 오류 0건은 curl 로 증명되지 않는다.** 실제 브라우저로 검증했다.

**검증 도구를 어디에 둘지 (사용자 결정 — 저장소 안 `e2e/`)**

- `frontend/` 에 devDependency 로 넣지 않았다 — Dockerfile 의 `npm ci` 가 devDependencies 까지 설치하므로 이미지 빌드가 느려지고, lock 파일이 바뀐다. E2E 프레임워크를 프로젝트 의존성으로 채택하는 것은 로드맵에 없는 결정이기도 하다
- 저장소 루트도 아닌 **`e2e/`** 로 정했다. `e2e/node_modules` 는 기존 `.gitignore` 규칙에 이미 걸리고, 스크립트는 커밋한다 — 문서를 `dev-docs/` 에 둔 이유(코드와 같은 커밋 이력)가 검증 스크립트에도 적용된다. Phase 5 CI 의 Smoke Test 에 쓸 자산이기도 하다
- 브라우저는 새로 받지 않았다. `channel: 'chrome'` 으로 **설치된 Chrome** 을 띄운다(Phase 4 프론트 검증 때와 같은 방식)

**`e2e/step5-check.mjs` — 대상은 `http://localhost:3000` 하나뿐이다.** 백엔드(:8092)로 직접 가지 않는다. 그러면 "같은 Origin 구조가 동작한다" 를 검증할 수 없다.

**검증 (2026-09-23, 실제 Chrome — 20 / 20 통과)**

```text
라우터 가드     /projects 직접 진입 → /login?redirect=/projects, 로그인 화면이 실제로 렌더
                (nginx try_files 가 없었으면 404 였다 — 화면이 그려진 것이 그 증거)
회원가입/로그인  가입 안내 → 로그인 → redirect 경로로 이동, 사이드바에 사용자 표시
refresh 쿠키    저장됨 / HttpOnly=true / Path=/api/auth / SameSite=Lax
                document.cookie 로 읽히지 않음 ← XSS 로 탈취되지 않는다는 실제 확인
화면 동작       Project 생성 → 목록 표시 + 소유 배지
새로고침        /projects 유지(로그인으로 안 튕김) + 데이터 표시
                = Access Token 이 메모리에서 사라진 뒤 refresh 쿠키로 복구됨
SPA 딥링크      /tasks/search 주소 직접 입력으로 진입 (404 아님)
오류 집계       JS 예외 0 / CORS 오류 0 / 네트워크 외 console.error 0
```

**검사가 틀렸던 것 (1차 18/19 → 수정 후 20/20)**

처음에 "console.error 0건" 으로 잡았더니 `Failed to load resource: 401` 로 실패했다. **앱이 잘못된 게 아니라 검사가 틀렸다** — 쿠키가 없는 첫 진입에서 `POST /api/auth/refresh` 가 401 을 받는 것은 설계된 흐름이고(`lib/api.ts` 의 401 → refresh → 재시도), 브라우저는 실패 응답도 console.error 로 남긴다. 응답을 URL 과 함께 따로 수집해 **예상 밖 4xx/5xx 가 0건인지**로 바꿨다. 관측된 것은 `401 POST /api/auth/refresh` 하나뿐이다.

> Phase 4 프론트 검증에서 `%2F` 를 기대해 첫 항목이 실패했던 것과 같은 종류다. **통과하지 않을 때 코드부터 의심하지 않는다.**

**재기동 검증**

```text
docker compose down && up -d --build
  → 재기동 전 계정으로 로그인 200(:3000 경유), 전에 만든 Project 그대로
  → Flyway "Successfully validated 7 migrations" (재적용 없음)
  → 새로 빌드된 스택에서 브라우저 스크립트 재실행 20/20
로컬 서버 잔존 없음 — java 프로세스 0개, 8092/5173 을 잡은 것은 Docker 포트 매핑뿐
```

## 완료 판단 — Phase 4 (2026-09-23)

```text
1. Pagination                       ✅  Project / Task 목록, PageResponse
2. Integration Test (Testcontainers) ✅  54개 통과, 의도적 결함 주입으로 검사 능력 확인
3. Docker                            ✅  Step 1~5 — frontend / backend / postgres 가 한 번에 뜬다
```

로드맵 §3.1 의 Phase 4 관련 검증 항목:

```text
Testcontainers 기반 Integration Test 로 인증/인가/Ownership/CRUD/검색/Pagination 검증   ✅
401 / 403 / Ownership 위반 / ADMIN 접근을 각각 테스트로 고정                            ✅
Docker Compose 로 전체 환경이 한 번에 뜨는지 확인                                       ✅
```

**Phase 4 의 작업은 모두 완료되었다.** 다음 Phase(5 — CI/CD: Jenkins / Kubernetes / Argo CD)로의 전환은 사용자 승인 후에만 수행한다(CLAUDE.md §8).

### 프론트 — 로그인과 백엔드 기능 화면 (2026-09-22)

**발견한 문제.** Docker 전에 화면으로 기능을 검증하려 하자, 프론트에 로그인 화면도 `Authorization` 헤더도 없어 **Phase 2 이후 모든 화면이 401 로 실패하고 있었다.** 화면은 Phase 1(인증 없음) 그대로였다. 사용자 요청으로 로그인 화면과, 백엔드에 있지만 화면에 없던 기능을 Claude Code 가 구현했다(Frontend 는 CLAUDE.md 상 Claude 가 구현해도 되는 영역).

범위 — 로드맵 Part A 의 "Backend 를 검증할 수 있는 최소한의 화면". Kanban DnD / Dashboard 고도화 등 Part B 기능은 넣지 않았다. **예외: refresh 자동 갱신** — 설계에서 "프론트의 동시 갱신 문제는 Part B" 로 미뤄둔 항목이지만, 백엔드에 이미 있는 기능을 화면에 붙이라는 요청 범위에 포함해 구현했다.

**백엔드 추가 — `GET /api/users/me` (사용자 결정)**

Access Token 에는 id 만 있고 role 은 매 요청 DB 에서 읽으므로(Phase 2 결정), 화면이 아이디 / 이름 / ADMIN 여부를 알 방법이 없었다. 로그인 설계에서 "내 정보 API 는 필요해지는 시점에 추가한다" 고 미뤄둔 것이 이 시점이다. 토큰에 role 을 넣는 대신 조회 API 를 두어 "토큰 무효화 문제를 만들지 않는다" 는 기존 결정을 유지했다.

- **`UserMapper.findById` 를 넓히지 않고 `findProfileById` 를 따로 뒀다.** 통합 테스트가 `/me` 의 `loginId` 가 null 인 것을 잡았다 — `findById` 는 JWT 필터가 매 요청 부르는 쿼리라 `ID, ROLE` 만 조회하도록 좁혀져 있었다. 넓히면 모든 요청의 비용이 는다
- 통합 테스트 1개 추가 (51개): 내 정보 / 비밀번호 미포함 / 승격이 재로그인 없이 반영 / 토큰 없음 401

**프론트 설계**

- **Access Token 은 메모리에만** (`lib/api.ts`) — 설계의 "응답 body → 프론트 메모리" 를 따른다. localStorage 에 두지 않는다(XSS 로 읽힌다). 새로고침하면 사라지므로 **앱 시작 시 refresh 쿠키로 세션을 복구**한다(`auth.bootstrap`, 라우터 가드 첫 이동)
- **`withCredentials: true`** — 5173 → 8092 는 Origin 이 달라 켜지 않으면 refresh 쿠키가 저장도 전송도 안 된다
- **401 → refresh → 한 번 재시도, refresh 는 single-flight.** 동시에 401 을 받은 요청들이 각자 refresh 하면 회전 때문에 두 번째 호출이 소진된 토큰을 내밀어 **재사용 탐지가 발동하고 로그인이 끊긴다.** 진행 중인 refresh 가 있으면 그 결과를 함께 기다린다. 한계: 탭 사이에는 묶이지 않는다
- **`/auth/*` 의 401 은 재시도하지 않는다** — 로그인 401 은 비밀번호 오류이지 토큰 만료가 아니다. 제외하지 않으면 틀린 비밀번호로 로그인할 때 남아 있던 쿠키로 갱신을 시도한다
- refresh 까지 실패하면 store 를 비우고 `/login?expired=1` 로. 로그아웃 시에도 다른 사용자의 데이터가 남지 않게 store 를 비운다
- 라우터 가드 / 메뉴 숨김 / 버튼 숨김은 UX 장치다. 권한 판단은 서버가 매 요청 다시 한다
- 로그인 후 redirect 는 앱 내부 경로(`/` 시작, `//` 제외)만 허용 — 외부 주소로 튕기는 open redirect 방지

**화면**

```text
로그인 / 회원가입 (/login)      사이드바 없음, 검증 실패는 필드별 문구, 세션 만료 안내
사이드바                        이름 / 아이디 / ADMIN 배지, 로그아웃, 관리자 메뉴(ADMIN 만). Settings 링크 제거(route 주석 상태)
Projects                        소유 / 참여 배지, 수정·삭제는 소유자·ADMIN 만, 멤버 모달(목록 / 아이디로 추가 / 제거), 오류 표시
Kanban                          담당자 지정(선택 프로젝트의 참여자만), 카드에 담당자, 프로젝트도 함께 로드("알 수 없음" 버그 수정),
                                프로젝트가 없으면 추가 버튼 비활성, 상태 이동은 PATCH
Task 검색 (/tasks/search, 신규)  keyword / 필터 6종 / 정렬 4종 / 방향 / 페이지 크기 / 이전·다음 / 전체 건수
사용자 (관리자) (/admin/users)   GET /api/admin/users 목록
Dashboard / Calendar            스스로 데이터를 불러오게 수정(다른 화면을 먼저 거치지 않으면 0 이던 버그),
                                전체 개수는 totalElements, 마감일 없는 Task 는 마감 예정 / 달력에서 제외
```

**검증 (2026-09-22, 실제 브라우저 — Playwright + 설치된 Chrome, 사용자 두 명 A / B)** — 37 / 37 통과

```text
비로그인 → /login?redirect=/projects, 로그인 후 그 경로로
틀린 비밀번호 → 문구, refresh 호출 0회 / 회원가입 검증 실패 → 필드별 문구
refresh 쿠키 HttpOnly 로 저장 / 프로젝트 생성 → 소유 배지, DB 소유자 = A
멤버 추가(없는 아이디 오류) → B 가 멤버로 / Task 생성 담당자 B → 카드 · DB 반영 / DOING 이동(PATCH 200)
B 화면: 참여 배지, 수정·삭제 버튼 없음, 멤버 모달은 안내만, Kanban 에 A 의 Task
검색: keyword(대소문자 무시, 설명) / status 필터 결과 없음 / 담당자 필터 1건
동시 401 두 건(강제) → refresh 1회(single-flight) → 재시도로 화면 정상
새로고침 → 로그인 유지 / USER 의 /admin/users → / / ADMIN 승격 → 배지 · 메뉴 · 사용자 목록
멤버 제거 → DB 담당 해제, B 목록에서 사라짐
B 의 refresh 토큰을 DB 에서 무효화 + 401 유도 → /login?expired=1 + 안내
로그아웃 → 쿠키 삭제, 보호 화면 → /login / 브라우저 JS 예외 0 / CORS 오류 0
```

검증 스크립트의 첫 항목이 처음에 실패했는데 **검사가 틀렸다** — vue-router 는 `redirect=/projects` 로 `/` 를 인코딩하지 않는데 `%2F` 를 기대했다. 동작은 정상이었고(바로 다음 항목 "로그인 후 redirect 경로로 이동" 통과) 검사를 고쳐 재실행했다.

**레이아웃** — `App.vue` 의 본문 좌우 여백(`pl-80 pr-80`, 각 320px)이 1280px 화면에서 본문을 약 400px 로 만든다. 전역 레이아웃은 기존 설계라 두고, Task 검색만 필터 2열 + 표 가로 스크롤로 맞췄다(1280 / 1920 스크린샷 확인). 다른 화면(Kanban 카드 폭 등)도 같은 이유로 좁다 — 레이아웃 조정은 Part B(UX 개선) 범위로 둔다.

**검증 중 발견 → 수정 — Task 가 있는 Project 삭제가 500 이던 문제 (2026-09-22, 사용자 결정: 409)**

소속 Task 가 있으면 `tasks.project_id` FK 에 걸려 `DataIntegrityViolationException` → catch-all **500 "서버 오류"** 였다. Task 를 함께 지우는 대신 **409 `PROJECT_HAS_TASKS`** 로 거절하기로 했다.

- **두 겹으로 막는다.** 삭제 전 `existsByProjectId` 로 확인해 명확한 409 를 주고, 확인과 DELETE 사이에 Task 가 생기는 경합은 FK 위반을 잡아 **같은 409** 로 바꾼다. 멤버 중복 추가(확인 + PK)와 같은 구조 — 확인은 응답을 위해, 제약은 최종 방어선으로
- 권한 검사가 먼저다 — 남의 Project 는 Task 가 있어도 409 가 아니라 404(존재를 알려주지 않는다)
- 테스트 3개 추가(54개): 409 + 아무것도 안 지워짐 → Task 삭제 후 200, 남의 Project 는 404, **FK 경합 경로**(TaskMapper mock 이 "Task 없음" 이라 답하는데 실제로는 있는 상황) → 409. FK 경합 테스트는 catch 를 잠시 빼 실패하는 것을 확인했다(의도적 결함 주입)
- 프론트 Projects 화면은 기존 오류 표시로 서버 문구("Task가 남아 있는 프로젝트는 삭제할 수 없습니다...")를 그대로 보여준다

**기타**

- 개발 DB 에 테스트 계정이 남는다 — E2E 실행마다 `e2ea…` / `e2eb…` 2개, 그중 `e2ea…` 는 ADMIN 으로 승격된다

### 완료 — 1. Pagination (2026-09-22)

위임받은 결정(추천 기본값):

- **offset 방식** — 로드맵 예시 `?page=0&size=20`. page 0 부터, size 기본 20 / 1~100, page 최대 10000
  - size 상한이 없으면 `size=100000` 으로 사실상 전체를 가져가 Pagination 의 의미가 없다
  - page 상한은 offset 의 본질적 비용 때문이다 — OFFSET 이 커질수록 DB 가 앞의 행을 읽고 버린다. 깊은 페이지가 필요해지면 cursor(keyset) 방식을 검토한다
  - offset 은 `long` 으로 계산한다(`page * size` int 오버플로)
- **응답** — `data` 가 배열에서 `{ content, page, size, totalElements, totalPages, hasNext }` 로 바뀌었다(`PageResponse`). **프론트 store 를 함께 고쳤다** — Part A 화면은 페이지 UI 없이 첫 페이지를 최대 크기(100)로 가져온다
- **개수 쿼리는 목록과 같은 조건 조각을 공유한다** — `TaskMapper.xml` 의 `<sql id="searchFromWhere">`, `ProjectMapper.xml` 의 `<sql id="accessibleByUser">`. 조건을 두 벌로 쓰면 `totalElements` 와 목록이 어긋난다(예: 권한 필터가 한쪽에만 걸려 남의 Task 개수가 새어 나감)
- **정렬 끝에 id** — Task 는 Phase 3 에서 이미 `T.ID` 를 붙였고, Project 는 이번에 `P.ID` 를 추가했다. 없으면 같은 정렬 값끼리의 순서가 요청마다 달라져 페이지 경계에서 중복 / 누락이 생긴다
- 두 쿼리(목록 / 개수)는 별도 문장이라 그 사이 데이터가 바뀌면 드물게 어긋날 수 있다(READ COMMITTED). 화면 표시용 값으로 보고 한 스냅샷으로 묶지 않았다
- `PageQuery` 와 `TaskSearchCondition` 을 별도 `@ModelAttribute` 로 받는다. 같은 쿼리 스트링에서 각자 필요한 필드만 바인딩된다

### 완료 — 2. Integration Test (2026-09-22)

**구성**

```text
TestcontainersConfiguration   postgres:16-alpine + @ServiceConnection (개발 DB 와 같은 16)
                              → datasource 가 컨테이너로 바뀌고 Flyway 가 V1~V7 을 빈 DB 에 처음부터 적용
IntegrationTestSupport        @SpringBootTest + MockMvc — Security 필터 체인 / JWT / 예외 핸들러 / MyBatis 를 모두 실제로 태운다
                              인증은 실제 회원가입 → 로그인 토큰. 테스트용 우회 인증을 두지 않는다
```

- **로컬 개발 DB(5434)를 더 이상 쓰지 않는다.** 이전 `BackendApplicationTests` 는 개발 DB 에 붙어 DB 가 꺼져 있으면 실패했고 개발 데이터를 건드릴 수 있었다. 첫 실행에서 테스트 로그로 `jdbc:postgresql://localhost:<임의포트>/test` 와 `Successfully applied 7 migrations` 를 확인했다 — **빌드 성공만으로는 어디에 붙었는지 알 수 없어서** 따로 확인했다
- **격리는 고유한 데이터로.** 테스트마다 사용자 / Project / Task 이름을 고유하게 만들고, 조회는 그 테스트가 만든 projectId 로 거른다. HTTP 레벨 테스트에서 `@Transactional` 롤백은 요청 처리 트랜잭션에 적용되지 않아 격리 수단이 되지 못한다
- ADMIN 은 테스트 안에서 JDBC 로 승격한다 — 재로그인 없이 같은 토큰이 ADMIN 으로 동작하는 것 자체가 "role 을 매 요청 DB 에서 읽는다" 는 Phase 2 결정의 검증이다
- **Transaction 테스트는 실패 주입이 필요해 `TaskMapper` 를 `@MockitoBean` 으로 바꾼다.** bean 구성이 달라 별도 컨텍스트(컨테이너)로 돈다. 그래서 이 클래스는 Task 를 만들지 않는 시나리오(멤버 제거)만 다룬다

**테스트 목록 (50개)**

```text
Auth (4)            로그인 토큰 / 쿠키 속성, 틀린 비밀번호 401 + 쿠키 없음, 토큰 없음 / 위조 401,
                    USER 관리자 API 403 → 승격 후 같은 토큰 200
RefreshToken (8)    회전, 쿠키 없음 401, 재사용 → family 전체 무효화, 다른 family 무영향,
                    로그아웃 삭제 쿠키 + 복사본 서버 무효화, 옛 쿠키 로그아웃 → 현재 쿠키도 무효,
                    로그아웃 멱등(없음 / 엉터리 / 두 번), 로그아웃 permitAll
ProjectOwnership(4) 소유자 = 토큰(body ownerId 무시), 남의 것 404 ×3 + DB 불변, 목록 필터 / ADMIN 전체, ADMIN 수정 시 소유자 유지
ProjectMember (6)   멤버 읽기 200 / 관리 403 ×3, 비참여자 404, 참여자 순서, 추가 실패(중복 / 소유자 409, 없는 아이디 404, 대소문자),
                    제거 → 접근 차단 + 담당 해제(소유자 담당 유지), 제거 멱등
Task (7)            남의 Project 에 생성 404, 남의 Task 404 ×4 + DB 불변, 남의 Project 로 이동 404 + DB 불변,
                    멤버의 Task 쓰기, 담당자 자격(외부인 / 비참여 ADMIN 400), PATCH 는 상태만 + updated_at, PATCH 검증 400
TaskSearch (12)     keyword 대소문자 / 설명, % _ 글자 취급, 공백 무시, 필터 6종 + AND, 생성일 범위 양 끝 포함,
                    Priority 의미 순서, DueDate NULLS LAST(양방향), UpdatedAt, 정렬 화이트리스트 / SQL 조각 400 + 고정 문구,
                    잘못된 값 / 범위 역전 400, ?admin=true&viewerId 위조 무시, 멤버 / ADMIN 검색 범위
Pagination (7)      25건 10/10/5 메타데이터 + 범위 밖 페이지, 동률 정렬에서 페이지 합집합 중복·누락 없음(3개 정렬),
                    totalElements 가 필터 / 권한 반영, 기본값 20, 경계 400(size 0·101·abc, page -1·10001), Project 목록
Transaction (1)     멤버 제거 중 담당 해제 실패 → 멤버 삭제 롤백
BackendApplication  컨텍스트 기동
```

**테스트가 실제로 잡는지 확인 (의도적 결함 주입, 2026-09-22)**

처음부터 전부 통과했기 때문에, 테스트가 무언가를 검사하는지 코드를 세 군데 일부러 망가뜨려 확인했다.

```text
ProjectService 읽기 검사를 항상 통과(true ||)   → 6개 실패 (Ownership / Member / Task 의 404 계열)
LIKE 이스케이프 제거                            → 1개 실패 (% _ 글자 취급)
ProjectMemberService.remove 의 @Transactional 제거 → 1개 실패 (롤백)
```

세 곳 모두 되돌린 뒤 50개 통과, 두 파일이 커밋된 내용과 diff 없음을 확인했다.

**테스트로 고정하지 않은 것**

- Access Token 만료 → 401 → 갱신 → 재시도 — 시계를 조작해야 한다(30분). 필요하면 짧은 만료 프로파일로 추가
- 동시성 — refresh 동시 회전 race(4단계에서 psql 로 재현한 것), 멤버 중복 추가 경합. 멀티스레드 테스트가 필요하다
- 3-3-B 의 rotate() 롤백(INSERT 실패 시 UPDATE 롤백) — `RefreshTokenMapper` 를 mock 하면 로그인 자체가 안 되어 이번 방식으로는 어렵다. spy 로 특정 호출만 실패시키는 방식을 검토

## Phase 3 기록 요약 (완료, 2026-09-22)

```text
핵심 CRUD 점검 (Ownership / Role 적용)     ✅  멤버십 도입에 맞춰 읽기 / 관리 두 등급으로 재정리
  ↓
Project 멤버십 (V6)                        ✅  범위 확대 — Assignee 의 전제 (로드맵 §2 조정 기록)
  ↓
상태(Status) 변경 API                      ✅  PATCH /api/tasks/{id}/status
  ↓
검색 — 제목 / 설명                          ✅
  ↓
필터 — Status / Priority / Project / Assignee / Due Date / Created Date   ✅
  ↓
정렬 — Created At / Updated At(V7) / Priority / Due Date                  ✅
```

**Phase 3 의 모든 항목이 완료됐다 (2026-09-22).** 아래 "Phase 3 기록" 참조. 같은 날 사용자 승인으로 Phase 4 로 전환했다.

## Phase 3 기록

### 결정 — Assignee: 멤버십까지 도입 (2026-09-22, 사용자 결정)

Phase 2-A 구조(소유자만 접근)에서는 담당자가 될 수 있는 사람이 소유자 본인뿐이다. 선택지는 제외 / 멤버십 도입 / 형식적 컬럼이었고 **멤버십 도입**을 택했다. 로드맵 §2 조정 기록에 범위 확대로 남겼다.

### 설계 — 멤버십과 접근 규칙

```text
참여자(participant) = 소유자(projects.owner_id) ∪ 멤버(project_members)

읽기 (findReadableOrThrow)     ADMIN / 소유자 / 멤버   — 아니면 404 (존재를 알려주지 않음)
관리 (findManageableOrThrow)   ADMIN / 소유자          — 읽기 불가면 404, 읽기만 가능(멤버)이면 403 PROJECT_FORBIDDEN

Project  조회 = 읽기 / 수정·삭제 = 관리
멤버     목록 = 읽기 / 추가·제거 = 관리
Task     모든 동작 = 부모 Project 읽기 (참여자는 Task 를 만들고 고치고 지울 수 있다)
```

- **소유자는 `project_members` 에 넣지 않는다.** 소유자의 단일 진실은 `projects.owner_id` 다. 두 곳에 두면 소유자 변경 시 두 곳을 맞춰야 한다. 그래서 소유자를 멤버로 추가하려 하면 409, 소유자 id 로 제거하면 멱등 200(변화 없음)
- **멤버에게 403, 비참여자에게 404.** Phase 2-A 의 "남의 것은 404" 는 존재를 숨기기 위해서였다. 멤버는 이미 존재를 알고 있으므로 숨길 이유가 없고, 404 를 주면 "보이는데 없다고 한다" 는 모순이 생긴다
- **초대는 로그인 아이디로.** 사용자는 서로의 내부 id 를 모른다. 회원가입과 같은 정규화(소문자)를 거친다. 없는 아이디는 404 `USER_NOT_FOUND`
- **중복 추가는 확인 + PK.** 확인과 INSERT 사이의 동시 요청은 `PRIMARY KEY (project_id, user_id)` 가 막고, `DuplicateKeyException` 을 같은 409 로 바꾼다
- **담당자는 참여자만.** 대상 Project(수정이면 옮겨 간 뒤의 Project) 기준으로 검사한다. ADMIN 도 참여자가 아니면 담당자가 될 수 없다. DB 제약으로 표현하려면 소유자와 멤버를 한 테이블에 모아야 해 서비스에서 검사한다
- **멤버 제거 = 멤버 행 삭제 + 그 Project 에서 맡던 Task 담당 해제, 한 트랜잭션.** 한쪽만 반영되면 "참여자가 아닌 담당자" 가 남는다. 멤버가 아니면(0 행) 담당 해제도 하지 않는다 — 소유자 id 가 넘어왔을 때 소유자의 담당이 풀리지 않게

### 설계 — 검색 / 필터 / 정렬 (`GET /api/tasks`)

- **조건은 전부 선택, AND 결합.** MyBatis `<where>` + `<if>`. 조건이 없으면 기존 목록과 같다(하위 호환)
- **조회자 정보는 검색 조건 객체에 싣지 않는다.** `TaskSearchCondition` 은 `@ModelAttribute` 로 바인딩되므로 setter 가 있는 필드는 전부 클라이언트가 채울 수 있다. 여기에 `admin` / `viewerId` 를 두면 `?admin=true` 로 전체를 볼 수 있다. `TaskMapper.search(c, viewerId, admin)` 의 별도 파라미터로만 넘긴다. 검증에서 `?admin=true&viewerId=소유자` 를 붙여도 자기 Task 만 나오는 것을 확인했다
- **기본값이 제한 쪽이다.** `admin` 이 false 면 참여 Project 로 제한한다. Phase 2-A 에서 "ownerId 가 null 이면 전체" 를 피한 것과 같은 기준 — 실수가 전체 노출이 아니라 빈 결과가 되게 한다
- **정렬은 `${}` 없이 `<choose>` 화이트리스트.** `ORDER BY` 의 컬럼과 방향은 값이 아니라 식별자라 `#{}` 바인딩이 안 되고, 그래서 `${sort}` 를 쓰고 싶어지는 자리다. 그게 SQL injection 의 전형적인 지점이다. `TaskSortField` / `SortDirection` enum 밖의 값은 바인딩 단계에서 400 이 되고, SQL 에는 문자열이 들어가지 않는다
- **Priority 정렬은 의미 순서.** VARCHAR 라 문자열 정렬하면 `HIGH < LOW < MEDIUM` 이 된다. `CASE` 로 LOW 1 / MEDIUM 2 / HIGH 3
- **Due Date 정렬은 `NULLS LAST`.** 마감일 없는 Task 는 방향과 무관하게 뒤로
- **동률은 `T.ID` 로.** 같은 정렬 값끼리 순서가 요청마다 바뀌지 않게 한다. Phase 4 Pagination 에서 페이지 경계가 흔들리지 않게 하는 전제
- **키워드는 `ILIKE` + 이스케이프.** 사용자가 입력한 `%` `_` `\` 는 와일드카드가 아니라 글자다(`ESCAPE '\'`). 공백만 있으면 조건을 적용하지 않는다. `LIKE '%…%'` 는 인덱스를 못 탄다 — 데이터가 커지면 trigram 인덱스 / 전문 검색을 검토한다(이번 범위 밖)
- **날짜 범위는 양 끝 포함.** `createdTo` 는 "그날 끝까지" 라 `< createdTo + 1일` 로 비교한다. from > to 는 `@AssertTrue` 로 400
- **참여하지 않은 `projectId` 로 거르면 빈 목록.** 404 가 아니다 — 목록 필터는 "보이는 것 중에서" 거르는 것이다
- **바인딩 실패 메시지를 고정 문구로.** `?status=FOO` 의 기본 메시지는 변환기 내부 문구와 클래스명을 담는다. `GlobalExceptionHandler` 에서 `isBindingFailure()` 면 "허용되지 않는 값입니다." 로 바꾼다

### 설계 — 상태 변경 / updated_at

- `PATCH /api/tasks/{id}/status` — 상태 한 필드만. PUT 은 전체를 보내야 해서, 화면이 모르는 필드(예: 새로 생긴 `assigneeId`)를 덮어쓸 수 있다. 프론트 `changeStatus` 도 PATCH 로 바꿨다
- `updated_at` (V7) — 기존 행은 `created_at` 으로 백필. 값은 SQL `NOW()` 로만 채운다(`update` / `updateStatus` / `clearAssignee`). V4 의 만료 판단과 같은 기준 — 애플리케이션 시계와 DB 시계를 섞지 않는다

### 스키마 (V6 / V7)

```text
V6  project_members (project_id FK ON DELETE CASCADE, user_id FK, created_at, PK(project_id, user_id))
    idx_project_members_user_id    "내가 멤버인 Project" 조회
    tasks.assignee_id (FK users, NULL 허용) + idx_tasks_assignee_id
    idx_tasks_project_id           V1 부터 없던 인덱스. Project 필터 / 접근 JOIN 이 모두 project_id 로 거른다
V7  tasks.updated_at (백필 → NOT NULL → DEFAULT NOW())
```

`ON DELETE CASCADE` 는 `project_members` 에만 — Project 를 지우면 멤버 관계도 의미가 없다. 사용자 삭제(`users`) 쪽은 지정하지 않았다(V5 와 같은 판단).

### 추가 / 변경된 API

```text
GET    /api/projects/{id}/members           참여자 목록 (OWNER 먼저, MEMBER 참여 순)   읽기
POST   /api/projects/{id}/members           { loginId }                               관리
DELETE /api/projects/{id}/members/{userId}  멱등, 담당 해제 포함                        관리
PATCH  /api/tasks/{id}/status               { status }
GET    /api/tasks                           ?keyword&status&priority&projectId&assigneeId
                                            &dueFrom&dueTo&createdFrom&createdTo&sort&direction
TaskRequest / TaskResponse  + assigneeId (+ updatedAt)
ProjectResponse             + ownerId (내가 관리할 수 있는지 화면이 판단할 근거)
```

새 오류 코드: `PROJECT_FORBIDDEN` 403 / `USER_NOT_FOUND` 404 / `MEMBER_ALREADY_EXISTS` 409 / `INVALID_ASSIGNEE` 400.

### 검증 기록 (2026-09-22 15:44, curl — 소유자 O / 멤버 M / 외부인 X / ADMIN, ADMIN 은 테스트 계정을 psql 로 승격)

```text
Flyway                       V6, V7 적용 (now at version v7)
멤버 관리
  O 가 M 추가(대문자 아이디)     200 (정규화)
  중복 / 소유자 본인 추가        409 / 409
  없는 아이디                   404 USER_NOT_FOUND
  M 이 멤버 추가                403 PROJECT_FORBIDDEN
  X 가 P1 에 추가               404 PROJECT_NOT_FOUND
  참여자 목록 (M / X)            OWNER, MEMBER / 404
멤버의 Project 접근
  M  GET / PUT / DELETE P1      200 / 403 / 403
  목록에 P1 (M / X)              있음 / 없음
Task / 담당자
  M 이 T1 생성(담당 M)            200
  담당 = X(비참여자)              400 INVALID_ASSIGNEE
  X GET T1 / M GET T2            404 / 200
검색 / 필터 (O, P1)
  기본                          T4 T3 T2 T1 (created DESC)
  keyword=login                 T4(LOGIN) T1(login) — 대소문자 무시
  keyword=50% / % / _           T3 만 — 글자로 취급 (이스케이프 없으면 % 는 전체와 일치)
  keyword=공백                   전체 (조건 미적용)
  status / priority / assignee / due 범위 / created 오늘 / createdTo=어제 / 남의 projectId / status+priority
                                각각 기대 결과, 어제·남의 것은 빈 목록
정렬
  PRIORITY DESC / ASC           HIGH→LOW / LOW→HIGH (의미 순서)
  DUE_DATE ASC / DESC           마감 없는 T3 가 양쪽 모두 맨 뒤
  sort=FOO / sort=ID; DROP ...  400, field=sort "허용되지 않는 값입니다."
  status=FOO / dueFrom=abc      400 (고정 문구) / dueFrom>dueTo 400
조회자 위조  X 가 ?admin=true&viewerId=O    자기 TX 만
상태 변경
  M 이 T2 → DONE                200, updated_at > created_at, 다른 필드 그대로
  X 가 변경 / status=FOO / 누락   404 / 400 / 400
  UPDATED_AT DESC 첫 번째        T2
멤버 제거
  O 가 M 제거                   200, T1 담당 39 → null, M 은 P1 / T1 모두 404, M 검색 0 건
  다시 제거 / 소유자 id 제거      200 / 200, 소유자 담당 유지
ADMIN
  검색 결과 = DB 전체 6 건, 참여자 목록 200, PUT P1 200(소유자 유지), 멤버 추가 200
  ADMIN 을 담당자로(비참여)       400 INVALID_ASSIGNEE
회귀  토큰 없음 401 / auto-mapping 경고 0 / gradlew test 통과 / 프론트 type-check 통과
```

검증 스크립트의 "ADMIN 검색에 T1·TX 모두?" 항목이 처음에 `grep -c`(줄 수)로 세어 한 줄짜리 JSON 에서 항상 1 이 나왔다 — **검증이 아니었다.** `grep -o | wc -l` 로 다시 세어 ADMIN 결과 6 건 = DB 6 건, O 결과에 TX 0 건을 확인했다.

### 남긴 것 (이번 범위 밖)

- 검색 성능 — `ILIKE '%…%'` 는 인덱스를 못 탄다. trigram / 전문 검색은 데이터가 커졌을 때 측정 후 검토
- 확인 후 쓰기 사이의 경합 — 담당자 검사 직후 그 사람이 멤버에서 제거되면 참여자가 아닌 담당자가 한 건 남을 수 있다. 빈도가 낮아 이번에는 두지 않았다. 막으려면 검사 + INSERT 를 한 트랜잭션에 두고 멤버 행을 잠가야 한다
- 멤버 스스로 나가기, 초대 수락 흐름, 멤버별 권한 세분화
- Pagination / 테스트 코드 고정 — Phase 4

### 완료 판단 — Phase 3 (2026-09-22)

로드맵 §4-A Phase 3 의 핵심 CRUD 점검 / 상태 변경 API / 검색 / 필터 6종 / 정렬 4종이 모두 구현되고 실제 요청으로 검증됐다. "모든 신규 API 가 처음부터 Ownership / Role 규칙을 포함한다" 도 멤버 API · 검색 · 상태 변경 모두 충족한다. **Phase 3 은 완료 조건을 충족했다고 판단한다. Phase 4 전환은 사용자 승인 후에 한다.**

## Phase 2 기록 (완료, 2026-09-22)

### Phase 2 작업 순서

```text
users 테이블 (V2 Migration)              ✅ 완료
  ↓
회원가입 + Password Hash                 ✅ 완료
  ↓
로그인 식별자 전환 (V3 Migration)        ✅ 완료 (실제 요청 검증 완료)
  ↓
로그인 1단계 — 자격 증명 검증            ✅ 완료 (토큰 없이 200 / 401)
  ↓
로그인 2단계 — Access Token 발급         ✅ 완료 (실제 발급 토큰 검증 완료)
  ↓
Spring Security 설정                     ✅ 완료 (실제 요청 6항목 검증 완료)
  ↓
JWT 검증 필터                            ✅ 완료 (실제 요청 9항목 검증 완료)
  ↓
Authentication (인증)                    ✅ 완료 (JWT 검증 필터 4단계에 포함)
  ↓
Authorization (Role: USER / ADMIN)       ✅ 완료 (실제 요청 7항목 검증 완료)
  ↓
Refresh Token (HttpOnly Cookie) + 로그아웃   ✅ 완료 (회전 + 재사용 탐지 + 로그아웃, 2026-09-22)
  ↓
[Phase 2-A] projects.owner_id (V5 Migration) + Ownership 검사   ✅ 완료 (2026-09-22, 실제 요청 검증 완료)
```

**Phase 2 의 모든 항목이 완료됐다 (2026-09-22).** 아래 "완료 — Phase 2-A Ownership / Phase 2 완료 판단" 참조. 같은 날 사용자 승인으로 Phase 3 으로 전환했다.

**`Authentication (인증)`은 JWT 검증 필터 4단계에 포함되어 완료했다** (2026-08-31, 사용자 확인). 4단계에서 `SecurityContext`를 채우고 컨트롤러가 `@AuthenticationPrincipal`로 사용자를 받는 것까지 끝나, 별도 항목으로 남은 작업이 없다. 로드맵 §4-A Phase 2의 구현 순서에서 두 항목의 경계가 명시되지 않았던 부분을 여기서 정리한다 — **다음 작업은 Authorization이다.**

**2026-08-21에 Refresh Token의 위치를 뒤로 옮겼다** (사용자 결정). 이전에는 Access Token 바로 다음이었다.

Refresh Token이 존재하는 이유는 Access Token이 **거절당하기 때문**인데, 검증 필터가 없는 동안에는 만료된 토큰을 들고 가도 모든 API가 200을 준다. 그 상태에서 만들면 `/api/auth/refresh`가 새 토큰을 뱉는 것까지만 확인되고, **정작 이 기능의 전부인 "만료 → 401 → 갱신 → 재시도"를 검증할 수 없다.**

로그인을 1·2단계로 쪼갠 것, Refresh를 로그인에서 떼어낸 것과 같은 판단이다 — 검증되지 않은 것 위에 얹지 않는다. 결과적으로 이 순서는 로드맵 §4-A Phase 2의 구현 순서(`Access Token → Spring Security → JWT 검증 → Authentication → Authorization`)와 정확히 일치하며, 로드맵이 위치를 지정하지 않은 "필요한 경우 Refresh Token을 추가한다"를 그 뒤에 붙인 형태다.

Refresh Token 테이블이 V4를 쓰게 되므로 Phase 2-A의 `projects.owner_id`는 V5가 된다.

### Phase 2 진행 상황

### 완료 — `users` 테이블 (`V2__add_users.sql`)

```sql
id          BIGSERIAL     PRIMARY KEY
email       VARCHAR(100)  NOT NULL UNIQUE
password    VARCHAR(100)  NOT NULL
name        VARCHAR(100)  NOT NULL
role        VARCHAR(20)   NOT NULL DEFAULT 'USER'
created_at  TIMESTAMP     NOT NULL DEFAULT NOW()
```

내린 결정과 근거:

- **`email`에 `UNIQUE` 제약** — 애플리케이션의 사전 조회만으로는 동시 요청에서 중복 가입을 막지 못한다 (Phase 1의 `projectId` TOCTOU와 같은 구조). 정합성을 실제로 보장하는 것은 DB 제약이고, 애플리케이션 검사는 UX용이다. 덤으로 로그인 조회(`WHERE email = ?`)의 인덱스가 된다
- **이메일 대소문자 — A안: 애플리케이션에서 소문자로 정규화 후 저장**
    - `UNIQUE`는 대소문자를 구분하므로 `Foo@x.com` / `foo@x.com`이 둘 다 가입된다. 제약만으로는 부족하다
    - B안(`LOWER(email)` 함수 기반 UNIQUE 인덱스 + 모든 조회에 `LOWER()`)은 우회로가 없다는 장점이 있지만, MyBatis로 SQL을 직접 쓰는 구조에서 조회마다 `LOWER()`를 기억해야 하고 빠뜨리면 조용히 전체 스캔이 된다
    - **정규화 위치 — Service로 확정.** 이메일을 다루는 규칙은 Service에 둔다
        - `toDomain()`에 두면 회원가입은 빠뜨릴 수 없지만, 로그인은 `toDomain()`을 거치지 않아 규칙이 두 계층으로 쪼개진다
        - Service에 두면 회원가입과 로그인이 같은 계층에서 대칭적으로 처리된다
        - 회원가입과 로그인 **양쪽 모두**에 적용해야 한다. 한쪽만 적용하면 대문자로 가입한 사용자가 로그인에 실패한다
        - **정규화가 중복 검사보다 먼저다.** 순서가 바뀌면 `Foo@x.com` 조회가 통과한 뒤 `foo@x.com`으로 저장하다 DB UNIQUE 위반 → 500이 된다
    - 사용자가 입력한 원래 표기는 보존되지 않는다 (A안의 수용한 트레이드오프)
    - **⚠ V3에서 정책 변경됨** — 정규화(받아서 소문자로 저장)가 아니라 **거부**(대문자가 있으면 400)로 전환했다. 아래 "진행 중 — 로그인 식별자 전환" 참조. 저장 직전 정규화는 안전망으로 남긴다
- **컬럼명 `password` 유지** — 로드맵 §4-A Phase 2의 User 구조 표기와 일치시켰다. `password_hash`가 "평문 금지"를 이름으로 알려준다는 장점이 있으나, 문서와의 일관성을 택했다
    - 이 컬럼에는 **BCrypt 해시만 저장한다. 평문은 절대 저장하지 않는다**
- **`VARCHAR(100)` 근거** — BCrypt 해시 60자 + Spring Security 알고리즘 접두사(`{bcrypt}`) 8자 = 68자. 향후 알고리즘 교체(Argon2 등) 여지를 포함해 100
    - `VARCHAR(60)`은 함정이다. `DelegatingPasswordEncoder`를 쓰면 접두사 때문에 저장이 실패한다
- **`role`에 CHECK 제약을 걸지 않았다** — 기존 `status` / `priority`와 동일하게 값 검증은 Java enum + Bean Validation이 담당한다는 프로젝트 기존 결정을 따랐다

검증:

```text
V1 · V2 모두 type = SQL, success = t                      ✅
users 인덱스가 users_pkey / users_email_key 두 개뿐        ✅
```

### 전환 중 겪은 실패 (Flyway 원칙 관련)

```text
1. 이미 적용된 V1__init.sql의 들여쓰기를 정리 → checksum mismatch로 기동 실패
   Flyway는 내용이 아니라 파일 전체의 checksum을 본다. 공백 변경도 다른 파일이다
   대응: 개발 단계이므로 볼륨째 재생성. flyway repair는 쓰지 않았다
        (repair는 이력이 깨진 것을 고치는 도구지 원칙을 우회하는 도구가 아니다)

2. UNIQUE 제약과 LOWER(email) UNIQUE 인덱스를 둘 다 만듦
   후자가 전자를 완전히 포함한다 (LOWER가 유일하면 원본도 반드시 유일)
   → 인덱스 2개의 쓰기 비용만 늘고, 조회가 어느 쪽을 타는지 쿼리 형태에 따라 갈린다

3. 위를 고치면서 UNIQUE만 떼고 인덱스는 남김 → 보장은 사라지고 비용만 남은 최악의 형태
   이름의 uk_ 접두사까지 남아 "대소문자 무시 유일성이 보장된다"는 오해를 만든다
   → 삭제
```

**원칙 정리 — 마이그레이션 수정 가능 시점**

```text
공유 전 (커밋/푸시 전, 내 개발 DB만)  → 고쳐도 된다. 볼륨 비우고 재적용
공유 후 (커밋·푸시했거나 배포됨)      → 수정 금지. 새 마이그레이션으로만
```

원칙의 이유는 "파일을 고치면 안 된다"가 아니라 **"다른 사람의 DB나 운영 DB에 이미 적용된 것을 되돌릴 수 없다"**다. 되돌릴 대상이 없으면 고쳐도 된다. 1분 전에 만든 인덱스를 지우는 V3를 남기는 것보다, 이력이 의미 있는 변경만 담는 편이 낫다.

### 완료 — 회원가입 API (`POST /api/auth/signup`)

```text
AuthController.signup → UserService.signup → UserMapper.insert
                        정규화 → 중복검사 → 해싱 → role → insert → UserResponse
```

구성 요소: `User` / `UserRole` / `UserMapper`(+XML) / `UserRequest` / `UserResponse` / `UserService` / `AuthController` / `EmailAlreadyExistsException` / `PasswordEncoderConfig`

내린 결정과 근거:

- **`spring-security-crypto`만 추가** (스타터 아님) — `spring-boot-starter-security`를 넣으면 즉시 모든 엔드포인트가 401이 되어 기존 Project/Task API가 막힌다. 이 단계에는 `PasswordEncoder`만 필요하므로 인증 흐름 도입과 분리했다. 스타터는 JWT 단계에서 추가한다
- **`PasswordEncoder`를 `@Bean`으로 분리** (`config/PasswordEncoderConfig`) — 해싱은 보안 정책 결정이지 DTO 변환의 책임이 아니다. DTO는 Spring 관리 대상이 아니라 주입도 받을 수 없다
    - Service는 `PasswordEncoderConfig`가 아니라 **`PasswordEncoder` 인터페이스**를 주입받는다. 설정 클래스에 의존하면 빈 생성 위치를 옮길 때 Service까지 고쳐야 하고, 테스트에서 빠른 인코더로 교체할 수 없다
    - `BCryptPasswordEncoder()` 기본 strength 10. 해싱 1회 약 50~100ms — 사람은 못 느끼지만 공격자에겐 치명적인 구간. 조정이 필요하면 고칠 곳은 이 빈 하나뿐이다
- **`signup()` 하나가 전 과정을 담당** — 정규화 → 중복검사 → 해싱 → role 세팅 → insert → `UserResponse` 반환
    - `UserResponse` 생성은 반드시 `insert` **다음**이다. 그 전에는 `id`가 null이다
- **검증 메서드는 `void` + 예외** — `validateEmailNotDuplicated`가 `boolean`을 반환하면 호출부에 `if`가 생기는데, 이 메서드는 `false`를 반환할 수 없어 항상 참인 분기가 된다. 반환값과 예외 두 가지 실패 표현을 섞지 않는다
- **`role`은 Service에서 명시적으로 `USER` 세팅** — DB의 `DEFAULT 'USER'`에 맡기지 않는다. 회원가입이 어떤 권한을 부여하는지가 SQL이 아니라 Java 코드에 드러나야 하고, 관리자 생성 경로가 생기면 어차피 명시가 필요하다. DB DEFAULT는 안전망으로 남긴다
- **201 Created + `ApiResponse<UserResponse>`** — 생성 API이므로 201. `ResponseEntity` 대신 `@ResponseStatus(HttpStatus.CREATED)`를 써서 "성공 응답에 `ResponseEntity`를 쓰지 않는다"는 기존 규칙을 지켰다
    - 201은 관례상 생성된 리소스를 함께 반환한다. body가 비면 클라이언트가 생성된 `id`를 알 방법이 없다
- **`keyProperty="id,createdAt"` / `keyColumn="id,created_at"`** — `created_at`은 DB가 `DEFAULT NOW()`로 만들므로, 받아오지 않으면 응답에서 null이 된다. 시각의 기준을 DB에 두면서 값도 회수하는 방식을 택했다 (Java에서 시각을 만들면 서버가 여러 대일 때 시계가 어긋난다)
- **`EmailAlreadyExistsException` → 409** — Phase 1에서 "해당 도메인 예외가 생기는 시점에 추가한다"고 미뤄둔 Conflict가 여기서 실현됐다. 로그는 `WARN` + 메시지만 (클라이언트가 고칠 수 있는 4xx)
- **저장된 해시에 `{bcrypt}` 접두사가 없다** — `BCryptPasswordEncoder`를 직접 쓰기 때문. 접두사는 `DelegatingPasswordEncoder`를 쓸 때 붙는다. 실제 저장 길이는 60자이고 `VARCHAR(100)`은 여유분이다

**남은 틈 (의도적으로 처리하지 않음)** — 사전 중복검사와 INSERT 사이에 동시 요청이 들어오면 DB `UNIQUE` 위반이 `DataIntegrityViolationException` → 500이 된다. Phase 1의 `projectId` TOCTOU와 같은 판단으로 지금은 두었다. **사전 검사는 UX용이고 정합성을 보장하는 것은 DB 제약이라는 점**만 분명히 해둔다

검증 (실제 요청, 2026-08-14):

```text
POST /api/auth/signup 정상           → 201, data.id=1, createdAt 채워짐        ✅
응답 JSON에 password 필드 없음                                                 ✅
같은 이메일 재시도                    → 409 EMAIL_ALREADY_EXISTS               ✅
Upper@Example.COM 가입               → DB에 upper@example.com 으로 저장        ✅
UPPER@example.com 재시도             → 409 (정규화가 중복검사보다 먼저)        ✅
비밀번호 7자                         → 400 VALIDATION_FAILED, fields=password  ✅
X-Request-Id 전달                    → 응답 헤더에 동일 값                     ✅
DB의 password 컬럼                   → $2a$10$ 로 시작하는 60자 해시           ✅
```

### 완료 — 로그인 식별자 전환 (`V3__add_login_id_and_relax_email.sql`)

로그인 식별자를 `email`에서 별도의 `login_id`로 옮긴다.

**로드맵 변경 기록** (`PROJECT_ROADMAP.md` §2 형식)

```text
무엇을 바꿨는가   §4-A Phase 2의 User 구조에 loginId 추가.
                 email은 UNIQUE 해제 + NULL 허용으로 완화
왜 바꿨는가       이메일이 아니라 별도 아이디로 로그인하는 형태를 택했다
바꾸지 않았다면   email이 로그인 식별자로 남는다. 기능상 문제는 없었다
영향             V3 마이그레이션 추가. 회원가입 API에 login_id 입력이 늘고
                 EmailAlreadyExistsException이 대체된다.
                 Phase 2-A의 projects.owner_id는 V4로 밀린다
                 (이후 Refresh Token 테이블이 V4를 차지해 V5로 다시 밀렸다.
                  위 "남은 작업" 참조)
```

**검토했으나 채택하지 않은 것**

- **PK 컬럼명을 `kid`로 변경** — JOSE/JWT에서 `kid`는 Key ID(서명 키 식별자)로 이미 예약된 이름이다. 하필 JWT를 도입하는 Phase에서 같은 단어가 두 의미로 쓰이면 코드 검색과 대화가 매번 섞인다. PK는 `id` 유지
- **로그인 아이디 컬럼명을 `id`로** — 다른 테이블은 전부 `id` = PK다. `users`만 의미가 달라지면 `WHERE id = ?`를 볼 때마다 테이블을 확인해야 하고, Phase 2-A의 `projects.owner_id`가 `users.id`가 아닌 값을 참조하게 되어 FK 이름이 거짓말을 한다. 더 위험한 건 V2까지 PK였던 `id`가 V3부터 의미가 뒤집힌다는 점 — 기존 참조가 **에러 없이** 다른 값을 가리킨다
- **컬럼명 `user_id`** — `project_id` / `owner_id`와 같은 형태라 "users를 가리키는 FK"로 읽힌다. `users` 안에 있으면 자기 참조처럼 보인다. `login_id`가 의도를 정확히 담는다
- **PK를 난수(UUID)로 변경** — 동기(URL의 순번 노출)는 타당하나, 접근을 막는 것은 Ownership 검사이지 난수가 아니다. 게다가 URL에 실제로 노출되는 건 project/task id이고 사용자 PK는 토큰 `sub`에나 들어가므로, `users`만 바꾸면 비용 대비 실익이 가장 적다. 하려면 세 테이블을 같은 기준으로 가야 하며 이번 단계 목표 밖이다

**마이그레이션 방식 — V2 수정이 아니라 V3 추가**

`origin/main`과 `origin/feat/phase2-auth-signup`이 모두 V2를 포함한 커밋(63422b3)을 가리키고 있었다. 즉 **이미 푸시됨** → 스스로 정한 기준(`공유 후 → 수정 금지`)에 따라 V3.

force push로 되돌릴 수는 있었으나, 그 판단을 시작하면 원칙이 "되돌릴 수 있는가"가 아니라 "귀찮은가"로 바뀐다. 또 이번엔 V3가 학습상으로도 낫다 — 아래 3단계 승격은 Phase 1-B의 학습 항목인 **Backward Compatibility / 배포 순서**가 실제로 발생한 첫 사례이고, 지금까지는 볼륨을 비우는 것으로 피해왔다.

**컬럼 추가의 3단계 승격**

```sql
ADD COLUMN login_id VARCHAR(30)          -- ① NULL 허용으로 먼저
UPDATE ... SET login_id = 'user' || id   -- ② 백필
ALTER COLUMN login_id SET NOT NULL       -- ③ 승격
ADD CONSTRAINT users_login_id_key UNIQUE (login_id)
```

- **바로 `NOT NULL`로 추가하면 실패한다.** 기존 행에 채울 값이 없기 때문. 운영에서 컬럼을 추가할 때 항상 부딪히는 벽이고, 해법이 이 3단계다
- **백필 값은 곧 걸 UNIQUE 제약을 반드시 만족해야 한다.** email의 로컬 파트(`@` 앞)는 충돌 가능성이 있어 쓰지 않았다. PK에서 유도하면(`'user' || id`) 유일성이 구조적으로 보장된다. 백필 값이 애플리케이션의 형식 규칙도 통과해야 한다는 점까지 고려했다
- **행을 삭제하는 마이그레이션은 만들지 않았다.** 지금은 테스트 계정 3건뿐이라 안전해 보이지만, 그 파일은 영구히 이력에 남고 언젠가 데이터가 있는 DB에서 실행된다
- **제약 이름을 추측하지 않고 실제 DB에서 확인했다** — V2가 이름을 지정하지 않아 PostgreSQL이 `users_email_key`로 자동 생성한 상태였다. 새로 거는 UNIQUE는 자동 생성 규칙과 같은 형태(`users_login_id_key`)로 **명시**했다

검증 (트랜잭션 안에서 실행 후 ROLLBACK, 실제 데이터 3행 대상):

```text
6개 문장 모두 성공                                          ✅
백필 결과 user1 / user2 / user3 — UNIQUE 충돌 없음          ✅
최종 제약: users_pkey(PK) / users_login_id_key(UNIQUE) 2개  ✅
users_email_key 제거됨                                      ✅
```

**적용 완료.** 실제 스키마 확인:

```text
version 3 · success = t                                        ✅
login_id  varchar(30)  NOT NULL · users_login_id_key UNIQUE    ✅
email     varchar(100) nullable · UNIQUE 없음                  ✅
```

### 적용 중 겪은 실패 — 마이그레이션이 락 대기로 멈춤

```text
증상   Flyway 로그가 "Migrating schema public to version 3"에서 진행되지 않음.
       에러도 타임아웃도 없이 그대로 멈춤

원인   DB 툴에서 실행한 select * from users u 가 커밋되지 않은 채 남아
       idle in transaction 상태로 users 테이블 락을 쥐고 있었다
       (26분째 열려 있었고 마지막 활동은 6분 전)

왜     단순 SELECT도 ACCESS SHARE 락을 잡는다. 평소엔 누구와도 충돌하지 않지만
       ALTER TABLE이 요구하는 ACCESS EXCLUSIVE와는 충돌한다.
       쿼리가 끝나도 커밋/롤백 전까지 락이 유지된다

진단   pg_stat_activity 에서 state = 'idle in transaction' 확인
       pg_blocking_pids() 로 대기 세션과 차단 세션의 관계를 확인

해결   해당 세션을 커밋/롤백/연결 종료 (pg_terminate_backend 도 가능)
```

**운영에서 이것이 장애가 되는 이유 — 락 대기는 뒤에 줄을 세운다**

`ALTER TABLE`이 락을 기다리기 시작하면 그 뒤에 오는 **모든** `users` 쿼리가 ALTER 뒤에 줄을 선다. 평범한 SELECT까지 포함해서. 즉 누군가 방치한 `idle in transaction` 하나 때문에 **1초짜리 마이그레이션이 테이블 전체를 정지시킬 수 있다.** 배포 중 서비스가 멈추는 전형적인 원인이다.

대응 (지금 도입하지 않고 기록만 — 로컬 개발 단계에서는 툴을 닫으면 해결된다):

```text
lock_timeout                          DDL 앞에 걸어 줄을 세우느니 빨리 실패하게 한다
idle_in_transaction_session_timeout   방치된 트랜잭션을 서버가 정리한다
```

`PROJECT_ROADMAP.md` §4-A Phase 1-B의 학습 항목 "Migration 실패와 복구 / 배포 순서"에 해당하는 사례다.

**따라오는 코드 변경 (완료)**

- `EmailAlreadyExistsException`이 **할 일을 잃는다.** email에 UNIQUE가 없으면 중복을 검사할 근거가 없고, 검사하면서 DB는 허용하는 것은 모순이다. `login_id` 중복용 예외로 대체한다. 409 CONFLICT 매핑과 "사전 검사는 UX용, 정합성은 DB 제약"이라는 판단은 그대로 재사용된다
- `User.loginId`, `UserMapper`의 `existsByEmail` → `existsByLoginId` / `findByLoginId`, `SignupRequest`에 loginId 추가
- **`login_id` 형식 — 영문 소문자 + 숫자, 4~30자** (상한은 컬럼 `VARCHAR(30)`과 일치시킨다)
    - `@Size(min = 4, max = 30)`과 `@Pattern("^[a-z0-9]+$")`을 **분리한다.** 하나의 정규식(`^[a-z0-9]{4,30}$`)으로 합치면 3자를 입력했을 때도 "형식이 올바르지 않습니다"만 나가서 무엇이 틀렸는지 알 수 없다. 길이와 문자 종류는 서로 다른 실패다
    - 백필 값 `user1` / `user2` / `user3`이 이 규칙을 만족한다 (소문자+숫자, 5자). 마이그레이션이 애플리케이션 규칙으로 만들 수 없는 값을 남기지 않는다는 조건을 충족
- **email의 대문자 거부는 `@Email`만으로 되지 않는다.** `@Email`은 대소문자를 문제 삼지 않으므로 제약을 하나 더 걸어야 한다

**대소문자 정책 — 정규화에서 거부로 변경**

`UNIQUE`는 대소문자를 구분하므로 `Boyeon` / `boyeon`이 둘 다 가입되는 문제는 그대로다. 이번에는 정규화가 아니라 **입력 자체를 거부**하는 방식으로 막는다.

```text
회원가입   login_id / email 에 대문자가 있으면 400 (형식 위반)
로그인     입력을 소문자로 정규화한 뒤 조회 — 대문자를 이유로 400을 내지 않는다
```

- **로그인에서는 거부하지 않는다.** 형식 규칙은 생성 시점의 정책이지 인증 시점의 정책이 아니다. 로그인에도 걸면 Caps Lock이 켜진 사용자가 401이 아니라 400 `VALIDATION_FAILED`를 받는다. 로그인 DTO를 따로 만들기로 한 것과 같은 이유
- **"대문자를 못 만드니 로그인 정규화도 불필요"는 오답이다.** 저장된 값이 전부 소문자인 것과, 입력을 소문자로 바꿔 조회하는 것은 별개다. 정규화를 빼면 Caps Lock 사용자는 영영 로그인하지 못한다
- **email까지 거부로 간 것은 인지하고 내린 결정이다.** 모바일 키보드의 자동 대문자 때문에 정상적인 이메일이 400을 받는 경우가 생기고, 주요 메일 제공자는 대소문자를 구분하지 않으므로 사용자가 겪어본 적 없는 동작이다. 완화책으로 **프론트 입력창에 `autocapitalize="none"` / `autocorrect="off"` / `spellcheck="false"`를 적용**한다 (Part B의 UX 단계가 아니라 로그인·회원가입 화면을 만들 때 함께)
- 저장 직전 정규화는 남겨둔다. 검증을 통과한 값에는 no-op이지만, 검증이 바뀌거나 우회되는 경로가 생겼을 때의 안전망이다

**V2 검증 기록 중 이 변경으로 무효가 된 항목** — 아래 두 줄은 "정규화" 정책 기준의 기록이다. V3 적용 후 "거부" 기준으로 재검증해야 한다.

```text
Upper@Example.COM 가입   → 저장 ✅   →  이제 400을 기대한다
UPPER@example.com 재시도 → 409  ✅   →  이제 400을 기대한다 (409에 도달하지 않는다)
```

**email UNIQUE 제거로 포기한 것 (인지하고 수용)**

"이 이메일의 계정"을 특정할 수 없게 된다. 비밀번호 찾기 / 이메일 인증 / 계정 복구가 이 전제 위에 서 있으므로, 해당 기능을 만들 때 다시 설계해야 한다. 또한 email 소문자 정규화의 목적이 "중복 방지"에서 "조회 일관성"으로 바뀌고, UNIQUE가 제공하던 email 조회 인덱스도 사라진다.

### 검증 기록 — 회원가입 (실제 요청, 2026-08-19)

```text
[정상]
전체 필드 정상                  → 201, id/loginId/createdAt 채워짐, password 필드 없음   ✅
email 생략                      → 201, email null (DB에도 NULL)                          ✅
user+tag@gmail.com              → 201  (@Email에 형식을 맡긴 결과)                       ✅
한글 name                       → 201, 저장/응답 모두 정상                               ✅

[login_id 형식]
Boyeon (대문자)                 → 400 VALIDATION_FAILED, fields=loginId                  ✅
abc (3자)                       → 400, fields 항목 1개 ("크기가 4에서 30 사이")          ✅
31자                            → 400                                                    ✅
bo_yeon (밑줄)                  → 400                                                    ✅
보연연연 (한글)                 → 400                                                    ✅
loginId 생략                    → 400 ("공백일 수 없습니다")                             ✅

[email]
Foo@Example.COM                 → 400, fields=email ("영문 소문자로 입력해주세요")       ✅
abc (형식 아님)                 → 400 ("올바른 형식의 이메일 주소여야 합니다")           ✅
"" (빈 문자열)                  → 201, 빈 문자열로 저장                                  ⚠ 아래 참조

[중복]
같은 loginId 재시도             → 409 LOGIN_ID_ALREADY_EXISTS                            ✅
같은 email, 다른 loginId        → 201 (id 4와 9가 동일 email 보유)                       ✅
BOYEON01 로 중복 시도           → 400 (검증이 중복검사보다 먼저 걸린다)                   ✅

[기타]
X-Request-Id 전달               → 응답 헤더에 동일 값                                     ✅
4xx 응답 body에 requestId 없음                                                            ✅
GET /api/projects · /api/tasks  → 200 (스키마 변경 회귀 없음)                            ✅
DB password                     → $2a$10$ 로 시작하는 60자 해시                          ✅
V3 백필 행 user1/user2/user3    → 그대로 유지                                            ✅
```

**3자 케이스가 확인해준 것** — `fields` 항목이 1개다. `@Size`와 `@Pattern`에서 길이 검사를 분리한 결과이며, 정규식이 길이까지 보던 때는 같은 필드에 오류가 두 개 붙었다.

**로그 검증 (실제 콘솔 출력, 대조군 포함)** — Phase 1부터 미검증으로 남아 있던 항목을 여기서 해소했다.

```text
LOGCHECK-SIGNUP    액세스 로그 2줄(--> / <--)만. password123 없음,
                   ==> Parameters 없음, $2a$ 해시 없음                       ✅
LOGCHECK-PROJECT   ProjectMapper.findAll 의 Preparing / Parameters 있음      ✅ (대조군)
LOGCHECK-TASK      TaskMapper.findById 의 Parameters: 1(Long) 있음           ✅ (대조군)
```

**대조군이 핵심이다.** signup에 `Parameters`가 없다는 것만으로는 "UserMapper만 껐다"와 "MyBatis 로깅이 통째로 꺼졌다"를 구분할 수 없다. 다른 매퍼의 SQL이 살아 있어야 설정이 정확히 겨냥됐음이 증명된다. (실제로 재시작 직후 요청이 없어 "둘 다 안 나온다"고 오판할 뻔했다.)

같은 로그가 Phase 1 항목도 함께 증명했다:

```text
요청 1건의 모든 로그에 동일 requestId (필터 2줄 + MyBatis 3줄)   ✅
예외로 끝난 요청(404)도 종료 줄에 status 기록                    ✅
4xx는 WARN + 메시지만, 스택트레이스 없음                         ✅
```

### 해결 — email 빈 문자열 (A안 적용)

`{"email": ""}` 이 201로 통과해 **빈 문자열로 저장된다.** `@Email` / `@Size` / `@Pattern("^[^A-Z]*$")` 모두 빈 문자열을 유효로 취급하기 때문이다.

결과적으로 **"이메일 없음"이 `NULL`과 `''` 두 가지로 표현된다.**

```text
id 5  noemail01   NULL       ← email 키 자체를 생략
id 8  emptymail   ''         ← email: "" 로 전송
```

문제가 되는 지점:

- `WHERE email IS NULL` 조회가 `''` 행을 놓친다. 이메일 보유 여부를 묻는 모든 쿼리가 두 조건을 다 봐야 한다
- 프론트엔드는 **비워둔 입력을 보통 `""`로 보낸다.** 즉 이 경로가 예외가 아니라 기본이 될 가능성이 높다
- 나중에 이메일 인증이나 알림을 붙일 때 `''`를 유효한 주소로 착각할 여지가 있다

선택지:

```text
A안  Service에서 blank → null 정규화        선택 항목을 비워 보낸 것을 400으로 막지 않는다
B안  @Pattern의 * 를 + 로 바꿔 빈 값 거부   400. null은 여전히 통과(@Pattern은 null을 유효로 본다)
```

**A안 채택.** email은 선택 항목인데 사용자가 비워둔 것을 형식 오류로 거부하면 "선택인데 왜 오류인가"가 된다. 정규화로 흡수하면 DB에는 표현이 하나만 남는다.

`normalizeEmail`이 blank 입력에 `null`을 반환하도록 바꿨다. 그 결과 호출부의 null 가드가 사라지고 email의 null 처리가 메서드 한 곳에 모였다.

```text
normalizeEmail(null)      → null
normalizeEmail("")        → null
normalizeEmail("A@B.COM") → "a@b.com"
```

`normalizeLoginId`에는 null 처리가 없다. `@NotBlank`가 보장하기 때문이며, **email만 선택 항목**이라는 차이에서 오는 정당한 비대칭이다.

구현 중 실제로 밟은 함정 (기록할 가치가 있음):

```text
1. if 안에서 email = null 로 "대입"하고 아래 return email.toLowerCase() 로 흘렀다
   → 방금 넣은 null을 그대로 역참조해 NPE. 두 경로 모두 500

   if 블록이 끝나는 것과 메서드가 끝나는 것은 다르다.
   값을 돌려주고 함수를 끝내는 것은 return 뿐이다

2. null 검사를 blank 검사보다 뒤에 두면 null.isBlank()에서 먼저 터진다
   email == null || email.isBlank() 순서여야 하고, || 의 단축 평가가 이를 보장한다
```

검증 (실제 요청):

```text
email 생략   → 201, DB NULL                  ✅
email ""     → 201, DB NULL                  ✅  (수정 전에는 '' 로 저장)
email "   "  → 400  (@Email이 먼저 차단한다)
대문자 email → 400, fields=email             ✅
```

`"   "`는 `normalizeEmail`의 `isBlank()`에 도달하기 전에 검증에서 걸린다. 즉 그 분기는 지금 도달하지 않지만, 검증 규칙이 바뀌었을 때를 위한 안전망으로 남긴다.

**남은 테스트 데이터** — 수정 전 요청으로 생긴 `''` 행(id 8·10·11)이 개발 DB에 남아 있다. 운영 데이터가 아니므로 정리하지 않았다.

### 해결 — 비밀번호 해시가 로그에 남던 문제

검증 중 발견했다. `AccessLogFilter`는 request body를 제외하도록 만들어 두었으나, **MyBatis가 `==> Parameters`로 바인딩 파라미터를 전부 출력하면서 BCrypt 해시가 콘솔 로그에 찍히고 있었다.**

```text
결정      평문 비밀번호 / 비밀번호 해시 / 발급된 토큰은 절대 남기지 않는다
실제      AccessLogFilter는 지켰지만 MyBatis가 흘리고 있었다
```

방어선을 한 군데(필터)만 보고 있었던 셈이다. 실제 요청을 돌려보지 않았다면 드러나지 않았을 종류의 문제다.

**대응 — `application.yaml`에 `com.jiralite.backend.mapper.UserMapper: INFO` 한 줄**

```text
선택한 것    UserMapper만 로그 레벨을 올린다
             Project/Task의 SQL 로그는 그대로 남아 MyBatis 학습에 지장이 없다
             Logback은 로거 이름이 계층적이므로 UserMapper.insert 등 하위도 함께 적용된다

택하지 않음  프로파일 분리 후 운영에서만 DEBUG 차단
             정석이지만 프로파일 체계가 아직 없다. Docker/CI(Phase 4~5)에서
             어차피 필요해지므로 그때 이 설정을 프로파일별로 옮긴다

택하지 않음  결정을 "개발에서는 허용"으로 완화
             지키는 비용이 한 줄이라 문서를 낮출 이유가 없었다
```

해시가 위험한 이유는 그 자체로 로그인이 되어서가 아니라 **오프라인 크래킹의 출발점**이 되기 때문이다. 그리고 로그는 DB보다 유출·복사·전파되기 쉽다. 지금은 콘솔뿐이라 위험이 낮지만, Observability 단계에서 로그 수집기가 붙으면 영속화되고 검색 가능해진다.

함정 — 로거 이름에 공백이 들어가면(`com.jiralite.backend. mapper.UserMapper`) YAML은 정상 키로 파싱하고 Logback도 그 이름의 로거를 만들지만, 실제 로거와 이름이 달라 **에러도 경고도 없이 조용히 무시된다.**

### 확정 — 로그인 / Access Token 설계 (구현 전)

구현 전에 내린 결정이다. **Access Token까지 이 결정대로 구현·검증을 마쳤다.** 아래 "완료 — 로그인 1단계" / "완료 — 로그인 2단계" 참조. Refresh Token 관련 항목은 아직 코드가 없다.

- **`sub` = PK `id`** — email이나 login_id는 변경 가능한 값이라 토큰이 가리키는 대상이 사라질 수 있다. PK는 불변. 단 JWT 스펙상 `sub`는 문자열이므로 변환이 양쪽에 생기고, **파싱 실패도 "잘못된 토큰"으로 처리**해야 한다
- **`role`을 토큰에 넣지 않고 매 요청 DB 조회** — 비용은 늘지만 탈퇴/권한강등이 즉시 반영된다. 토큰 무효화 문제를 애초에 만들지 않는 선택. 결과적으로 토큰에는 `sub` + `exp`만 담는다 (email / name도 넣지 않는다)
    - JWT는 **서명된 것이지 암호화된 것이 아니다.** payload는 누구나 디코딩해 읽는다
- **TTL 30분**, HS256(대칭키). 검증자와 발급자가 분리될 때 의미가 생기는 RS256은 API Gateway 단계의 이야기다
    - **키가 설정되지 않으면 기동 실패(fail fast).** 랜덤 키 자동 생성은 재시작마다 기존 토큰을 무효화하면서 원인을 숨긴다. Flyway `baseline-on-migrate`에서 얻은 교훈과 같다 — "기동 실패는 신호다. 그 신호를 끄는 옵션을 켜두지 않는다"
- **Access Token은 응답 body → 프론트 메모리(Pinia), Refresh Token은 HttpOnly Cookie**
    - **Refresh는 이번 단계에서 하지 않고 분리한다.** Access Token 발급이 검증되지 않은 상태에서 갱신 흐름을 얹으면 문제가 생겼을 때 원인 분리가 안 된다 (로드맵 §2)
        - 당시에는 "바로 다음 작업"으로 뒀으나, 2026-08-21에 **Authorization 이후로 다시 미뤘다.** 같은 논리를 한 단계 더 적용한 결과다 — 토큰을 거절하는 주체(검증 필터)가 없으면 갱신 흐름도 검증할 수 없다. 위 "남은 작업" 참조
    - Refresh 도입 시 딸려오는 것: 저장 테이블(V4), 회전과 재사용 탐지, `/api/auth/refresh`, 로그아웃, `allowCredentials` / 쿠키 `Path` 스코프 / `SameSite` / CSRF 검토 → 아래 "확정 — Refresh Token 설계"에서 확정했다
- **로그인 요청 DTO를 새로 만든다.** 기존 `UserRequest` → `SignupRequest` 리네이밍
    - 재사용하면 회원가입의 `@Size(min=8)`이 로그인에도 걸린다. 비밀번호 정책을 강화한 순간 기존 사용자가 **401이 아니라 400**을 받는다. 정책은 가입 시점의 규칙인데 인증 시점에 적용되는 셈. 로그인은 `@NotBlank` 정도면 충분하다
- **응답은 토큰만.** 사용자 정보를 함께 주면 프론트가 편하지만 "내 정보" API가 아직 없다. 필요해지는 시점에 추가한다 (§9)
    - 상태 코드는 **200**. 리소스를 생성한 것이 아니라 자격 증명을 교환했다
- **실패 예외는 하나** (`InvalidCredentialsException` 등) → 401 `INVALID_CREDENTIALS`
    - "사용자 없음"과 "비밀번호 틀림"을 구분해 응답하면 로그인 API가 **계정 존재 여부 확인 도구**가 된다 (User Enumeration)
    - 예외를 둘로 나누고 핸들러에서 같은 응답을 줄 수도 있지만, 나뉘어 있으면 언젠가 누군가 "UX 개선"으로 메시지를 다르게 만든다. 하나면 구조적으로 불가능하다. `validateEmailNotDuplicated`를 `void` + 예외로 만든 것과 같은 판단
    - 401은 "인증되지 않음", 403은 "인증은 됐으나 권한 없음". 이름과 달리 로그인 실패는 401이다
    - **타이밍 공격 방어(사용자 없을 때도 더미 해시 비교)는 하지 않는다.** 응답 시간 차이로 계정 존재가 샐 수 있으나 지금 우선순위가 아니다
- **실패 로그에 `login_id`를 남긴다** — 무차별 대입 탐지와 지원 대응에 쓴다. email과 달리 사용자가 공개를 전제로 만드는 값이라 PII 부담이 작다
    - 평문 비밀번호 / 비밀번호 해시 / 발급된 토큰은 **절대 남기지 않는다**
    - 4xx이므로 `WARN` + 메시지만, 스택트레이스 없음 (기존 정책 유지). 4xx 응답 body에 `requestId`를 넣지 않는 규칙도 그대로
- **401을 만드는 경로가 곧 두 개가 된다** — 로그인 실패는 Service → `GlobalExceptionHandler`를 정상적으로 타지만, 다음 단계의 "토큰 없음/만료"는 필터 단계라 Advice를 타지 않는다. 두 경로가 같은 `{success, data, error}` 봉투를 만들어야 하므로, 봉투 조립부를 재사용 가능한 형태로 둔다 (단, `AuthenticationEntryPoint`를 지금 미리 만들지는 않는다)
- **`spring-boot-starter-security`는 여전히 추가하지 않는다.** 넣는 순간 기존 Project/Task API가 전부 401이 된다. 이번 단계에 필요한 것은 JWT 생성 라이브러리뿐이고, 스타터는 검증 필터 단계에서 추가한다
- **로그인 실패 횟수 제한 / 계정 잠금은 범위 밖** — 상태 저장이 필요해 단일 인스턴스 전제가 깨진다. TODO

### 완료 — 로그인 1단계 (자격 증명 검증, 토큰 없음)

**로그인을 두 단계로 나눴다.** 1단계는 아이디/비밀번호가 맞는지만 판정하고 토큰은 발급하지 않는다.

```text
1단계   정규화 → 조회 → BCrypt 대조 → 성공 200(data: null) / 실패 401
        DB와 PasswordEncoder만 관여한다. jjwt는 아직 쓰지 않는다

2단계   성공 경로에 토큰 발급을 끼워넣는다
        서명 / TTL / secret 설정만 새로 검증하면 된다
```

Refresh를 로그인에서 떼어낸 것과 같은 논리다. 자격 증명 대조가 검증되지 않은 상태에서 토큰 발급을 얹으면 401이 나왔을 때 "대조가 틀렸나, 토큰 생성이 터졌나"를 분리할 수 없다.

응답을 `ApiResponse<Void>`(`data: null`)로 둔 덕분에 2단계에서 버릴 코드가 없다. 손댈 곳은 `login()`과 컨트롤러의 **반환 타입뿐**이고, 조회·대조·401 로직은 그대로 남는다.

구현 형태:

```text
LoginRequest              @NotBlank 두 개. SignupRequest와 분리된 상태 유지
UserService.login()       void. 정규화 후 validateCredentials 위임
validateCredentials()     조회 → null 확인 → matches → User 반환
                          (반환값은 1단계에서 미사용. 2단계의 sub = user.getId() 용)
InvalidCredentialsException(loginId)  → 401 INVALID_CREDENTIALS
```

**`validateCredentials`가 `User`를 반환하지만 서비스 밖으로는 나가지 않는다.** `login()`이 `void`라 도메인 객체가 컨트롤러에 도달하지 않는다.

#### 구현 중 실제로 밟은 함정 (기록할 가치가 있음)

```text
1. 빈 User를 만들어 encodedPassword 자리에 user.getPassword()(null)를 넘겼다
   → matches(평문, null)이 항상 false. 아이디도 비밀번호도 맞는데 항상 401

   근본 원인은 파라미터 설계였다. 검증 메서드가 스스로 조회하는데
   해시를 밖에서 받도록 만들어 두니, 호출부가 줄 수 없는 값을 지어내야 했다

   메서드가 스스로 구할 수 있는 값을 파라미터로 받으면
   호출부는 그것을 채우려고 없는 데이터를 만들어낸다

2. null 검사를 user가 아니라 user.getLoginId()에 걸었다
   → 없는 아이디면 NPE로 500. 401이어야 할 자리에 서버 오류가 나가고
     "이 아이디는 없다"가 상태 코드로 새어나간다

   normalizeEmail에서 밟았던 것과 같다. 역참조하기 전에 참조 자체를 확인한다

3. 서비스를 void로 바꾸자 컨트롤러가 login()을 호출하지 않게 됐다
   → 형식만 맞으면 무조건 200. 새로 만든 로직이 한 번도 실행되지 않았다

   void는 값이 아니라 인자 자리에 놓을 수 없다.
   ApiResponse.success(userService.login(...)) 가 컴파일되지 않자
   호출을 지우는 것이 가장 빠른 길이 되어 버렸다

   예외 기반 흐름에서는 반환값으로 성공을 확인하지 않는다.
   예외 없이 다음 줄에 도달했다는 사실 자체가 성공의 증거다
```

세 함정 모두 **컴파일은 통과했다.** 실제 요청을 보내지 않았다면 드러나지 않았을 종류다.

#### 검증 기록 — 로그인 (실제 요청, 2026-08-20)

```text
[정상]
맞는 아이디 + 맞는 비밀번호     → 200, data: null (User도 password도 없음)  ✅
SWAGGERTEST (대문자)            → 200  정규화 확인                          ✅

[실패]
맞는 아이디 + 틀린 비밀번호     → 401 INVALID_CREDENTIALS                   ✅
없는 아이디                     → 401  (500이 아니다 — NPE 수정 확인)       ✅
loginId 공백                    → 400  (검증이 인증보다 먼저)               ✅
password 공백                   → 400                                       ✅

[로그]
실패 시 loginId가 남는다        "Login failed: nosuchuser"                  ✅
평문 비밀번호 / 해시 없음                                                    ✅
UserMapper SQL 로그 없음        findByLoginId의 Preparing/Parameters 없음   ✅
대조군 ProjectMapper/TaskMapper SQL은 살아 있음                              ✅
```

`findByLoginId`는 `PASSWORD`를 조회해야 한다 — BCrypt는 salt가 해시에 박혀 있어 저장된 해시 없이는 대조가 불가능하다. 그래서 **비밀번호로 조회하는 SQL은 성립하지 않는다**(`WHERE login_id = ? AND password = ?`는 영원히 0건). 이 새 쿼리에도 기존 `UserMapper: INFO` 설정이 적용되는지를 이번에 처음 확인했다.

#### 측정된 타이밍 차이 (수용된 위험)

```text
없는 아이디                 401 (4~5ms)
있는 아이디 + 틀린 비밀번호  401 (64~75ms)
```

**약 12배.** 없는 아이디는 조회 직후 예외를 던지지만, 있는 아이디는 BCrypt 대조에 ~60ms를 쓴다. 응답 시간만으로 계정 존재 여부를 알 수 있다.

설계 단계에서 "타이밍 공격 방어는 하지 않는다"고 결정했으므로 그대로 둔다. 다만 "샐 수 있다"가 이제 추정이 아니라 **측정값**이다. 나중에 더미 해시 비교를 넣을지 판단할 때 이 수치를 근거로 쓴다.

### 완료 — 로그인 2단계 (Access Token 발급)

1단계에서 예고한 대로 **손댄 곳은 반환 타입뿐이다.** 조회·대조·401 로직은 한 줄도 바뀌지 않았다.

```text
LoginResponse             String accessToken 단일 필드. of(String) 팩토리
                          도메인을 받지 않으므로 from()이 아니라 of()
JwtTokenProvider          security/ 패키지. @Component, 생성자에서 JwtProperties 주입
  secretKey               생성자에서 1회 생성해 필드 보관
  createAccessToken(Long) sub / iat / exp만 담아 서명한 문자열 반환
validateCredentials()     void → User 반환 (조회는 여전히 1회)
UserService.login()       void → LoginResponse
AuthController.login()    ApiResponse<Void> → ApiResponse<LoginResponse>
```

`JwtTokenProvider`를 `config/`가 아니라 `security/`에 뒀다. `config/`의 다른 클래스(`WebConfig` / `JwtProperties`)는 **기동 시점에 설정을 구성**하는 것들이고, 이것은 요청마다 호출되어 실제 일을 하는 컴포넌트다. 다음 단계의 JWT 검증 필터가 같은 자리에 들어온다.

**`SecretKey`를 생성자에서 만드는 이유는 재사용이 아니라 fail fast다.** `Keys.hmacShaKeyFor`는 키 길이를 검증하므로, 생성자에서 만들면 secret이 잘못됐을 때 첫 로그인이 아니라 **기동 시점에** 터진다. 짧은 secret으로 바꿔 기동 실패를 실제로 확인했다.

#### 구현 중 실제로 밟은 함정 — 알고리즘이 조용히 바뀌어 있었다

**결정은 HS256이었는데 실제로는 HS384로 서명되고 있었다.**

```java
.signWith(secretKey)   // ← 알고리즘 미지정
```

jjwt는 알고리즘을 명시하지 않으면 **주어진 키가 감당할 수 있는 가장 강한 HMAC 알고리즘을 고른다.**

```text
키 ≥ 512bit → HS512
키 ≥ 384bit → HS384    개발용 secret 55바이트 = 440bit → 여기에 걸렸다
키 ≥ 256bit → HS256
```

문제는 알고리즘이 무엇이냐가 아니라 **알고리즘이 secret 길이에 따라 조용히 바뀐다**는 점이다. 운영에서 `JWT_SECRET`을 64바이트로 바꾸면 HS512가 된다. 발급만 하는 지금은 아무 일도 나지 않지만, 검증 필터가 특정 알고리즘을 기대하도록 짜이면 **환경마다 다르게 터진다.**

```java
.signWith(secretKey, Jwts.SIG.HS256)   // 명시하면 키 길이와 무관하게 고정
```

명시하면 키가 모자랄 때 예외로 터진다. 이 프로젝트가 지켜온 fail fast와 같은 방향이다.

**이 함정은 지금까지의 것들과 결이 다르다.** 로그 노출 2건은 *새어나간* 것이었고 로그를 보면 드러났다. 이건 **컴파일도 통과하고 요청도 200으로 성공하는데 결정과 다르게 동작한** 경우다. 발급된 토큰의 헤더를 직접 디코딩하기 전까지는 어디에도 나타나지 않았다.

> 응답이 성공했다는 것은 **의도한 대로 동작했다는 증거가 아니다.** 나가는 값 자체를 열어봐야 하는 종류가 있다.

#### 검증 기록 — Access Token (2026-08-21)

발급된 토큰을 직접 디코딩해 확인:

```text
HEADER  : {"alg":"HS256"}                              결정과 일치 (수정 후)  ✅
PAYLOAD : {"sub":"1","iat":...,"exp":...}
  sub                 "1" — 문자열, PK 기준                                  ✅
  role / email / name 없음 — payload는 누구나 읽는다는 전제 유지             ✅
  exp - iat           1800초 = 30분, accessTokenExpiration 반영              ✅
```

실제 요청으로 확인:

```text
[정상]
맞는 자격 증명    → 200, data.accessToken에 토큰 문자열                      ✅

[실패 — 1단계 동작 유지]
틀린 비밀번호     → 401 INVALID_CREDENTIALS (토큰 없음)                      ✅
없는 아이디       → 401                                                      ✅
loginId / password 공백 → 400 (검증이 인증보다 먼저)                         ✅

[기동]
짧은 secret       → 기동 실패 (fail fast 확인 후 원복)                       ✅

[로그]
로그 전체에서 "eyJ" 검색 → 0건                                               ✅
```

`AccessLogFilter`에는 **응답 body를 읽는 경로 자체가 없다.** method / uri / status / 소요시간만 남긴다. 토큰이 샐 자리가 구조적으로 없다는 것을 이번에 코드로 확인했다 (Phase 1에서 "로그인 요청 대비"로 만들어 둔 전제의 검증).

#### `@Size(min = 32)`가 보장하는 것과 못 하는 것

`JwtProperties.secret`의 `@Size(min = 32)`는 **문자 수**를 센다. HS256이 요구하는 것은 **32바이트**다. 처음에는 이 둘이 어긋날 수 있다고 봤지만, UTF-8에서는 어떤 문자든 최소 1바이트이므로 `바이트 수 ≥ 문자 수`가 항상 성립한다. **32자를 통과했으면 32바이트는 보장된다.** 길이에 관해서는 이 검증으로 충분하다.

못 막는 것은 **엔트로피**다. 개발용 `jira-lite-local-dev-secret-key-do-not-use-in-production`은 55바이트지만 읽을 수 있는 영어 문구라 실제 추측 난이도는 길이가 시사하는 것보다 훨씬 낮다. `@Size`는 이것을 통과시킨다. 개발용으로는 문제없다. 아래 "확인이 필요한 것"에 운영 항목으로 남긴다.

### 확정 — JWT 검증 필터 / Spring Security 설계 (구현 전, 2026-08-21)

**다음 작업의 설계다. 구현 전에 결정만 고정한다.** Access Token / Refresh Token과 같은 방식이다.

#### 스타터 추가의 파급 (결정과 무관하게 발생하는 것)

`spring-boot-starter-security`를 추가하는 순간 자동 설정이 켜지고, 손대지 않은 기존 API가 전부 영향을 받는다.

```text
모든 요청에 인증 요구      Project/Task API 10개가 401
폼 로그인 / 기본 사용자     /login 리다이렉트, 콘솔에 랜덤 비밀번호
CSRF 보호 활성화          POST /api/auth/login 이 403이 된다
세션 생성                 JSESSIONID. STATELESS를 지정하지 않으면 JWT와 이중 상태가 된다
```

- **CSRF를 끄더라도 "왜 지금은 꺼도 되는가"를 기록해야 한다.** 근거는 "쿠키를 쓰지 않으므로 CSRF 표적이 아니다"인데, **Refresh Token을 쿠키로 넣는 순간 이 전제가 깨진다.** 근거를 안 남기면 그때 재판단할 계기가 없다
- **CORS는 Security 필터 체인에서 따로 처리해야 한다.** 현재 `WebConfig`의 설정은 MVC 레벨이고 Security 필터가 그보다 바깥이라, Security가 먼저 거절하면 CORS 헤더 없이 응답이 나간다. **브라우저에는 "CORS 에러"로 보이고 실제 원인인 401은 어디에도 나타나지 않는다.** 프리플라이트(`OPTIONS`)도 인증 없이 오므로 함께 막힌다

#### 결정 5가지 (2026-08-21 확정)

```text
1. UserDetailsService          도입하지 않는다
2. 토큰 검증 실패              SecurityContext를 채우지 않고 통과시킨다
3. Authentication의 principal  AuthUser(Long id, UserRole role)
4. AccessDeniedHandler(403)    이번에 구현하지 않는다 → Authorization 단계
5. Swagger 경로                permitAll. 운영 노출은 프로파일 도입 시점의 TODO
```

**1번이 가장 무거운 결정이었다.** 나머지 넷은 되돌리기 쉽지만 1번은 인증 구조 전체의 모양을 정하고 Refresh Token 설계에도 영향을 준다.

- **A안(도입 안 함)의 근거** — `UserDetailsService`는 "자격 증명으로 사용자를 찾아 비밀번호를 대조한다"를 위한 추상화인데, JWT 검증 시점에는 비밀번호가 관여하지 않는다. 필요한 것은 "이 id의 사용자가 아직 유효한가"뿐이라 **용도가 맞지 않는 추상화를 끼워 넣는 꼴**이 된다. `ProjectService`를 interface+impl로 나누지 않은 것과 같은 판단이다
    - 이미 `UserService.login()`이 조회와 BCrypt 대조를 직접 한다. 도입하면 인증 경로가 둘로 보인다
    - **⚠ 이 결정은 코드에 쓰지 않으면 지켜지지 않는다.** 스타터의 자동 설정이 기본 `UserDetailsService`를 만들고 있었다. 아래 "1·2단계"의 해결 항목 참조
- **로드맵과의 관계.** 로드맵 §4-A Phase 2는 "Spring Security를 사용해 인증과 인가의 흐름을 이해한다"고 요구한다. 이 결정을 택해도 `SecurityFilterChain`, 필터 체인 순서, `SecurityContextHolder`, `AuthenticationEntryPoint`, `@PreAuthorize`는 모두 Security의 것을 쓰고 **안 쓰는 것은 `UserDetailsService` 하나뿐**이므로 로드맵의 요구를 충족한다고 본다
    - 검토했으나 택하지 않은 것: **표준 경로(B안)를 한 번 겪어보는 것 자체를 학습 목적으로 삼는 방향.** 방어 가능한 선택이었으나, 용도가 맞지 않는 추상화를 학습을 위해 끼워 넣는 것보다 위의 판단을 우선했다
- **2번 A안의 근거** — B안(필터가 즉시 401)은 `permitAll` 경로까지 막는다. 프론트가 인터셉터로 모든 요청에 토큰을 붙이면, **만료된 토큰을 든 채로 다시 로그인하려는 순간 로그인이 401로 막혀 갱신도 재로그인도 못 하는 상태**가 된다. A안은 "필터는 판단하지 않는다 — 누구를 막을지는 인가 설정이 결정한다"로 관심사가 나뉜다
    - A안에서도 실패 사유는 로그로 남긴다: 헤더 없음(정상) / Bearer 형식 아님 / 서명 불일치 / 만료 / `sub` 파싱 실패. **토큰 값 자체는 남기지 않는다** (BCrypt 해시·평문 비밀번호와 같은 자리)
- **3번 C안의 근거** — A안은 컨트롤러가 도메인에 접근하게 되고 `password` 해시가 `SecurityContext`에 상주한다. B안은 role이 필요할 때 재조회가 생긴다. 어차피 role을 매 요청 조회하기로 했으므로 **조회한 값을 버리지 않고 담는** C안이 낫다. Phase 2-A의 Ownership 검사가 이 값을 쓴다

#### 401 응답 봉투 (`AuthenticationEntryPoint`)

Security 필터는 DispatcherServlet 바깥이라 **`@RestControllerAdvice`를 타지 않는다.** 401 봉투를 만드는 곳이 두 군데가 된다.

다만 `ApiResponse` / `ErrorResponse`가 `dto/`의 공용 record이므로 EntryPoint에서 그대로 조립해 `ObjectMapper`로 직렬화하면 된다. **봉투 구조가 두 벌로 갈라질 위험은 없다.**

```text
status        401
contentType   application/json;charset=UTF-8   빠뜨리면 한글 메시지가 깨진다
code          UNAUTHORIZED
requestId     넣지 않는다 (4xx에는 넣지 않는 기존 규칙 유지)
로그           WARN + 메시지만 (4xx 정책 유지)
```

**여기서 Phase 1에서 미뤄둔 검증 항목이 닫힌다** — `RequestIdFilter`의 `@Order`(`HIGHEST_PRECEDENCE + 10`)가 Security 기본값(-100)보다 앞이라는 전제. 계산상으로는 앞이지만 **실제 401 응답의 헤더와 로그로 확인**하는 것이 이 항목의 요지다.

#### 열어둘 경로

```text
permitAll      POST /api/auth/signup, POST /api/auth/login
               /swagger-ui/**, /api-docs/**
authenticated  나머지 전부
```

- **메서드까지 지정한다.** `/api/auth/**`를 통째로 열면 나중에 붙을 Refresh·로그아웃이 열린 채로 시작된다
- **`/error` 주의** — Security가 막을 때 서블릿 컨테이너가 `/error`로 포워딩하면 원래 오류가 401로 덮인다. 2번 A안에서는 EntryPoint가 직접 응답을 쓰므로 포워딩이 없을 것으로 보이나 확인이 필요하다. 증상이 나오면 의심할 자리로 기억해둔다

#### 확인해둘 함정

```text
필터에 @Component를 붙이면 두 번 실행된다
  Boot가 서블릿 컨테이너에 자동 등록하고 Security 체인에도 등록되기 때문
  기존 RequestIdFilter / AccessLogFilter는 체인 밖이라 @Component가 맞다
  JwtAuthenticationFilter는 등록 방식을 의식해서 정해야 한다
  → SecurityConfig에서 new 로 생성하기로 확정. 아래 "1·2단계" 참조

SessionCreationPolicy.STATELESS 미지정 시 세션이 생긴다
  JWT를 쓰면서 JSESSIONID로도 인증되는 상태가 된다

매 요청 DB 조회는 SQL 로그에 남지 않는다
  UserMapper가 INFO로 눌려 있다 (BCrypt 해시 노출 방지)
  "조회가 도는지" 로그로 확인하려 하면 안 보인다

탈퇴/삭제된 사용자의 토큰
  서명은 유효하나 DB에 행이 없다 → 401
  role을 토큰에 넣지 않고 매 요청 조회하기로 한 이유가 이 경우다. 실제로 확인할 가치가 있다

"없어야 할 것이 없다"는 확인은 기동 성공과 함께 봐야 한다
  기동에 실패한 앱의 로그에서는 무엇을 세도 0건이다
  부재를 확인할 때는 존재해야 할 것(Started BackendApplication 등)을 대조군으로 둔다
```

### 완료 — Spring Security 설정 (필터 없이 체인만, 2026-08-26)

**JWT 검증 필터는 일부러 체인에 넣지 않았다.** 스타터 도입의 파급과 토큰 검증 로직을 한 번에 다루면 401이 났을 때 원인이 체인 설정 / 필터 / 토큰 파싱 세 곳으로 갈라진다. 로그인을 1·2단계로 쪼갠 것, Refresh를 뒤로 민 것과 같은 판단이다. 먼저 "인증 안 된 요청이 401이 된다"를 토큰 없이 확정했다.

```text
build.gradle              spring-security-crypto → spring-boot-starter-security 교체
                          스타터가 crypto를 포함하므로 BCryptPasswordEncoder는 그대로 동작
config/SecurityConfig     SecurityFilterChain 한 개 + CorsConfigurationSource 빈
  csrf                    disable (근거를 코드 주석으로 남김)
  formLogin / httpBasic   disable
  sessionManagement       STATELESS
  authorizeHttpRequests   POST /api/auth/signup, POST /api/auth/login (메서드까지 지정)
                          /swagger-ui.html, /swagger-ui/**, /api-docs/**
                          anyRequest().authenticated()
  exceptionHandling       JwtAuthenticationEntryPoint
security/JwtAuthenticationEntryPoint
                          401 + application/json;charset=UTF-8 + ApiResponse.error 봉투 직접 작성
                          WARN 로그는 method / URI 만 (Authorization 헤더 값은 남기지 않는다)
config/WebConfig          삭제
```

#### CORS를 `CorsConfigurationSource` 빈 하나로 합쳤다 (`WebConfig` 삭제)

Security 필터가 DispatcherServlet보다 바깥이라 MVC 레벨 설정은 Security가 거절한 응답에 적용되지 않는다. 두 벌을 유지하면 **설정이 두 개인데 어느 쪽이 먹는지 모르는 상태**가 된다 — 설정이 없는 것보다 나쁘다. `CLAUDE.md`의 CORS 절도 함께 갱신했다.

옮기면서 밟은 것: **`CorsRegistry`와 `CorsConfiguration`은 기본값이 다르다.** 전자는 미지정 시 기본값이 채워지지만 `new CorsConfiguration()`은 전 필드가 null이라 아무것도 허용되지 않는다. 옮길 때 원래 명시돼 있지 않던 값(`maxAge` 등)까지 직접 써야 했다.

`allowCredentials`는 **`false`로 둔다.** 쿠키를 하나도 쓰지 않는 지금 켜면 얻는 것이 없고, CSRF를 끈 근거("쿠키를 쓰지 않으므로")와 설정이 어긋난 채 남는다. 무엇보다 Refresh Token을 쿠키로 넣을 때 `false → true`로 바꾸는 그 순간이 CSRF 재판단과 프론트 `withCredentials`를 강제로 떠올리게 하는 자리다. 미리 켜두면 그때 아무것도 걸리지 않는다.

#### 구현 중 실제로 밟은 함정 — Swagger 진입 경로가 매처에 안 걸렸다

```text
/swagger-ui/index.html   200   ← 매처 /swagger-ui/** 에 걸린다
/swagger-ui.html         401   ← 진입 경로. 점(.)이지 슬래시(/)가 아니라 안 걸린다
```

`application.yaml`의 `springdoc.swagger-ui.path`가 `/swagger-ui.html`이고, 브라우저는 이 주소로 먼저 들어간다. **`/swagger-ui/index.html`을 직접 치면 열리기 때문에 "Swagger는 열린다"고 착각하기 쉬운 자리다.** 세 경로(`/swagger-ui.html`, `/swagger-ui/index.html`, `/api-docs`)를 따로 찍어서 발견했다.

매처에 `/swagger-ui.html`을 추가해 해결했다. 설정을 코드에 맞추려고 `swagger-ui.path`를 바꾸는 길도 있었지만 순서가 거꾸로다.

#### 검증 기록 — Spring Security 설정 (실제 요청, 2026-08-26)

```text
POST /api/auth/login              200   CSRF가 POST를 막지 않는다                     OK
GET  /api/projects (헤더 없음)     401   {"success":false,"error":{"code":"UNAUTHORIZED"}}
                                        charset 살아있어 한글 안 깨짐
                                        requestId 필드 없음 (4xx 규칙 유지)          OK
  응답 헤더 X-Request-Id           있음  RequestIdFilter가 Security보다 앞            OK
  응답 헤더 Set-Cookie             없음  STATELESS 동작                              OK
OPTIONS /api/projects             200   Allow-Origin / Allow-Methods
                                        Expose-Headers: X-Request-Id                OK
GET  /swagger-ui.html             302   → /swagger-ui/index.html (매처 추가 후)      OK
GET  /swagger-ui/index.html       200                                               OK
GET  /api-docs                    200   /api-docs/** 가 하위 0개도 매칭              OK
```

**여기서 Phase 1에서 미뤄둔 항목이 닫혔다** — `RequestIdFilter`의 `@Order`(`HIGHEST_PRECEDENCE + 10`)가 Security 기본값(-100)보다 앞이라는 전제. 계산이 아니라 실제 401 응답 헤더로 확인했다. Security 필터가 거절한 응답에도 요청 ID가 붙으므로 **인증 실패를 서버 로그와 대조할 수 있다.** 프리플라이트 응답의 `Access-Control-Expose-Headers: X-Request-Id`까지 나왔으니 브라우저에서도 읽힌다.

모든 응답에 `Vary: Origin`이 붙은 것이 CORS가 MVC가 아니라 Security 체인에서 돌고 있다는 증거다.

#### 구현 중 정리한 것

- `AuthenticationEntryPoint`는 **Spring Security가 제공하는 인터페이스**다. 처음에 같은 이름의 인터페이스를 직접 선언했고, `javax.naming.AuthenticationException`(JNDI의 것)이 자동 import로 딸려왔다. 이름이 흔한 타입은 import 줄의 패키지를 확인해야 한다
- 구현체는 `security/`에 두고 이름을 `JwtAuthenticationEntryPoint`로 구체화했다. `SecurityConfig`는 인터페이스 타입으로 주입받으므로 패키지를 옮겨도 영향이 없었다
- `commence()`는 `ResponseEntity`를 반환할 수 없다. 서블릿 필터 층이라 `HttpServletResponse`에 직접 쓴다. **상태·Content-Type을 본문보다 먼저** 세팅해야 한다 — 본문을 쓰기 시작하면 응답이 커밋되고 이후 헤더 변경이 조용히 무시된다
- `response.sendError()`를 쓰지 않았다. 서블릿 컨테이너가 `/error`로 포워딩해 봉투가 덮인다 (설계 문서의 "`/error` 주의" 항목)

### 완료 — JWT 검증 필터 1·2단계 (등록 / 헤더 추출, 2026-08-27)

필터를 한 번에 완성하지 않고 단계로 쪼갰다. 지금까지와 같은 이유다 — 401이 났을 때 원인이 **등록 방식 / 헤더 추출 / 토큰 파싱**으로 갈라지지 않게 한다.

```text
1단계  아무것도 안 하는 필터를 체인에 등록만 한다        ✅ 완료
2단계  Authorization 헤더에서 토큰 문자열만 꺼낸다       ✅ 완료
3단계  파싱 + 예외 삼키기                          ✅ 완료
4단계  DB 조회 + SecurityContext 채우기            ✅ 완료
5단계  회귀 확인 + 문서 갱신                      ✅ 완료
```

#### 등록 방식 — `SecurityConfig`에서 `new` (확정)

`@Component` / `@Bean` 어느 쪽도 붙이지 않는다. 붙이면 Boot가 서블릿 필터로도 등록해 **체인 밖에서 한 번 더 돈다.** `FilterRegistrationBean`으로 자동 등록을 끄는 길도 있으나 "등록했다가 취소하는" 구조가 된다. 이 필터는 Security 체인 안에서만 의미가 있으므로 애초에 빈으로 두지 않는다.

대가는 **의존성을 손으로 넘겨야 한다는 것**이다. `SecurityConfig`가 생성자로 `JwtTokenProvider`를 받아 `new JwtAuthenticationFilter(...)`에 전달한다. 주입 지점이 눈에 보이는 한 곳에 모이는 것은 오히려 이득이다.

앵커는 `UsernamePasswordAuthenticationFilter`. `formLogin`을 껐으니 그 필터는 체인에 없지만 `addFilterBefore`의 기준은 **타입의 체인상 위치**이지 실제 존재 여부가 아니다. 중요한 것은 `AuthorizationFilter`(인가 판정)와 `ExceptionTranslationFilter`(401 발생)보다 앞이라는 점이다.

```text
DisableEncodeUrlFilter, WebAsyncManagerIntegrationFilter, SecurityContextHolderFilter,
HeaderWriterFilter, CorsFilter, LogoutFilter, JwtAuthenticationFilter,
RequestCacheAwareFilter, SecurityContextHolderAwareRequestFilter,
AnonymousAuthenticationFilter, SessionManagementFilter,
ExceptionTranslationFilter, AuthorizationFilter
```

`CorsFilter` 뒤라 프리플라이트도 안전하다. 계산이 아니라 기동 로그(`Will secure any request with filters:`)로 확인했다.

#### 헤더 추출 — `Bearer` 대소문자를 구분한다 (확정)

`startsWith("Bearer ")`로 엄격하게 판별한다. RFC 6750상 인증 스킴 이름은 대소문자를 구분하지 않으므로 **규격보다 좁게 받는 선택**이다. 프론트를 직접 만드는 상황이라 방어 가능하다고 판단했다. 외부 클라이언트가 붙는 시점에 재판단할 자리다.

```text
접두사 상수 BEARER_PREFIX 를 두고 substring(BEARER_PREFIX.length())
  → 숫자 7을 직접 쓰면 접두사 문자열과 자르는 길이가 따로 관리되어 어긋난다
header == null 을 || 왼쪽에
  → short-circuit 이라 헤더 없는 요청에서 startsWith 가 호출되지 않는다
```

#### 해결 — 결정 1번이 자동 설정에 의해 무력화되어 있었다

**결정은 "`UserDetailsService`를 도입하지 않는다"였는데, 기동 로그를 보니 하나가 만들어져 있었다.**

```text
INFO  UserDetailsServiceAutoConfiguration - Using generated security password: 02473160-...
INFO  InitializeUserDetailsManagerConfigurer - Global AuthenticationManager configured with
                                               UserDetailsService bean with name inMemoryUserDetailsManager
```

`spring-boot-starter-security`는 `UserDetailsService` / `AuthenticationProvider` 빈이 **하나도 없을 때** 기본 인메모리 사용자(`user` + 랜덤 비밀번호)를 만든다. `SecurityFilterChain` 빈을 정의해도 이 자동 설정은 꺼지지 않는다.

당장 뚫리지는 않는다 — `formLogin` / `httpBasic`을 껐으므로 그 계정으로 들어올 경로가 없다. 문제는 성격이다.

```text
결정과 실제가 다르다        문서에는 "도입하지 않았다"고 적혀 있는데 컨텍스트에는 존재한다
나중에 조용히 열린다        누군가 httpBasic 을 켜는 순간 의도하지 않은 계정이 이미 살아 있다
기동마다 비밀번호가 로그로   랜덤이지만 남는 것은 남는 것이다
```

**HS256이 HS384로 조용히 바뀌어 있던 것과 같은 종류다.** 컴파일도 통과하고 요청도 정상인데 결정과 다르게 동작하며, 기동 로그를 직접 읽기 전에는 어디에도 드러나지 않았다.

> 결정은 문서에 적는 것으로 지켜지지 않는다. **코드에 쓰지 않은 결정은 프레임워크의 기본값이 대신 정한다.**

대응 — 자동 설정을 명시적으로 제외했다.

```java
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
```

이제 결정 1번이 코드에 드러난다. **로그인이 깨지지 않는다는 점이 결정 1번이 옳았다는 증거이기도 하다** — `UserService.login()`이 조회와 BCrypt 대조를 직접 하고 `AuthenticationManager`를 쓰지 않기 때문이다. 표준 경로(B안)를 택했다면 이 자동 설정을 뺄 수 없었다.

#### 검증 기록 — 1·2단계 (실제 요청, 2026-08-27)

로그 파일이 없어(콘솔 전용) `--logging.file.name`으로 파일 로그를 켜고 **8093 포트에 별도 인스턴스**를 띄워 확인했다. 개발 중인 8092 인스턴스는 건드리지 않았다.

```text
[1단계 — 등록]
요청 1건당 "JWT filter:" 로그 1줄        이중 등록 없음                        ✅
기동 로그의 필터 목록                     JwtAuthenticationFilter < AuthorizationFilter  ✅

[2단계 — 헤더 추출]  네 요청 모두 401 이 정상. 보는 것은 상태 코드가 아니라 로그다
헤더 없음                → (token: false)                                      ✅
"Bearer <토큰>"          → (token: true)                                       ✅
접두사 없이 토큰만        → (token: false)                                      ✅
"bearer <토큰>" 소문자    → (token: false)   대소문자 구분 동작                  ✅

[자동 설정 제외 후]
generated security password / inMemoryUserDetailsManager  → 0건                ✅
Started BackendApplication                                → 정상 (대조군)       ✅
POST /api/auth/login                                      → 200, 토큰 127자     ✅
GET  /api/projects (헤더 없음)                             → 401                 ✅
GET  /swagger-ui.html                                     → 302                 ✅
```

로그에 다음 단계가 할 일이 그대로 보인다.

```text
[s2-bearer] AnonymousAuthenticationFilter - Set SecurityContextHolder to anonymous SecurityContext
```

**토큰이 있는데도 익명으로 채워졌다.** 아직 컨텍스트를 채우지 않으니 당연하며, 3·4단계가 뒤집어야 할 줄이 이것이다.

#### 확인 과정에서 밟은 것 — 부재 확인에는 대조군이 필요하다

자동 설정 제외를 확인하려고 재기동했는데 **포트 충돌로 앱이 아예 뜨지 못했고, 세고 있던 "0건"은 그대로 0이었다.** 앱이 안 떴으니 당연히 0이다.

`Started BackendApplication`을 함께 확인해서 걸렀다. "200이 의도한 동작의 증거가 아니다"와 같은 종류이며, **부재를 증명할 때는 존재해야 할 것을 대조군으로 둬야 한다.**

#### 토큰 값을 확인하는 법 (로그를 쓰지 않고)

"토큰을 로그에 남기지 않는다"와 "제대로 잘렸는지 확인한다"가 충돌하는 자리다. 정리해둔다.

```text
1순위  디버거 브레이크포인트     화면에만 보이고 어디에도 남지 않는다
2순위  값이 아니라 성질을 찍는다  length() / startsWith("ey") / 점(.)의 개수
        → 셋이면 "제대로 잘렸는가"는 판정되고, 셋 다 토큰을 복원할 수 없다
3순위  3단계의 파싱 결과가 대신 증명한다
        접두사가 안 잘림 → MalformedJwtException
        한 글자 잘림     → SignatureException
        정상             → Claims 반환
```

PowerShell로 확인할 때도 같은 기준을 적용한다. `$T`를 그대로 출력하지 않고 `$T.Length`만 본다.

### 완료 — JWT 검증 필터 3단계 (파싱 + 예외 삼키기, 2026-08-31)

토큰 문자열을 실제로 파싱하고, 실패하면 **예외를 삼킨다.** `SecurityContext`는 아직 채우지 않는다 — 그것은 4단계다.

3단계 안에서도 다시 쪼갰다. 3-2를 따로 둔 것이 이번 단계의 수확 대부분을 만들었다.

```text
3-1  파싱 호출만 끼워넣는다 (예외 처리 없이)     sub 가 찍히는지
3-2  깨진 토큰을 보내 예외가 안 잡힐 때를 직접 본다
3-3  JwtException 을 잡아서 삼킨다
3-4  회귀 확인
```

#### 코드

```java
if (token != null) {
    try {
        Claims claims = jwtTokenProvider.parseClaimsToken(token);
        log.debug("JWT parsed: sub={}", claims.getSubject());
    } catch (JwtException e) {
        log.debug("JWT invalid: {}", e.getClass().getSimpleName());
    }
}

filterChain.doFilter(request, response);
```

세 상태가 코드에 그대로 드러난다.

```text
토큰 없음      if 밖으로 통과        정상 흐름. 판정은 AuthorizationFilter 몫
토큰 유효      JWT parsed: sub=      4단계가 여기에 컨텍스트 채우기를 끼워넣는다
토큰 무효      JWT invalid: 예외명    컨텍스트 비운 채 통과 → EntryPoint 401
```

내린 결정과 근거:

- **catch 안에서 `response`를 건드리지 않는다.** 직접 `setStatus(401)`을 쓰면 401 봉투를 만드는 곳이 `JwtAuthenticationEntryPoint`와 필터 두 벌이 된다. 컨텍스트를 비운 채 통과시키면 이미 검증된 EntryPoint 경로가 그대로 재사용된다 — **401을 만드는 주체를 하나로 유지한다**
- **`filterChain.doFilter`를 `try` 안에 넣지 않는다.** 넣으면 컨트롤러/서비스에서 올라온 `JwtException`까지 필터가 삼킨다. 지금은 그런 경로가 없지만 Refresh Token 단계에서 서비스가 refresh 토큰을 파싱하기 시작하면 생긴다. `try` 범위는 파싱 두 줄까지다
- **만료를 따로 잡지 않는다.** `ExpiredJwtException` / `MalformedJwtException` / `SignatureException`을 `JwtException` 하나로 받는다. 만료를 구분해야 하는 것은 프론트가 "만료 → 갱신 재시도"와 "위조 → 로그아웃"을 나눠야 하는 Refresh Token 단계이고, 그때 `error.code`를 나눈다. 지금 나누면 쓰는 곳 없는 분기가 된다
- **로그는 `e.getClass().getSimpleName()`까지.** `getMessage()`는 jjwt가 토큰 일부를 담는 경우가 있고, 스택트레이스는 남기지 않는다. 잘못된 토큰은 예외 상황이 아니라 **정상적인 거절 경로**다. `warn`이 아니라 `debug`인 이유도 같다

#### 3-2에서 발견 — 401 봉투가 나와도 의도의 증거가 아니다

예외를 안 잡은 상태로 깨진 토큰을 보냈다. **예상은 500 + 봉투 아님이었는데, 클라이언트는 401 + 정상 봉투를 받았다.** 그런데 서버 안에서는 스택트레이스가 나 있었다.

```text
JwtAuthenticationFilter 에서 SignatureException
  ↓ Security 체인을 거슬러 올라감 (EntryPoint 안 탐)
  ↓ AccessLogFilter 의 finally 통과    ← status 를 200 으로 읽음
  ↓ RequestIdFilter 의 finally 통과    ← MDC 제거됨
  ↓ Tomcat 이 잡아서 ERROR 로그 + ERROR dispatch → GET /error
  ↓ /error 는 permitAll 이 아니다 → anyRequest().authenticated()
  ↓ 익명이므로 거절 → JwtAuthenticationEntryPoint → 401 봉투
```

**401 봉투는 "잘 처리돼서"가 아니라 `/error` 재요청이 우연히 인증에 걸려서 나온 것이다.** `/error`를 `permitAll`로 열어뒀다면 Whitelabel 500 페이지가 그대로 나갔을 것이다.

> `UserDetailsService` 자동 생성, HS384로 조용히 바뀐 알고리즘에 이어 **세 번째 사례**다. 이번엔 200이 아니라 **401 봉투마저** 의도의 증거가 아니었다. 응답만 보고 판정하면 안 되고, 봐야 할 것은 서버 로그다.

3-2를 별도 단계로 두지 않고 바로 `try-catch`를 썼다면 이 경로는 발견되지 않았다. **고치기 전에 고장난 모습을 직접 본다**는 것이 여기서 실제로 값을 했다.

#### 3-3이 동시에 고친 것 (같은 요청, 같은 401 응답)

| 항목 | 3-2 | 3-3 |
|---|---|---|
| `JWT invalid: SignatureException` | 없음 | 한 줄 |
| ERROR 스택트레이스 | 있음 | 없음 |
| `Securing GET /error` | 있음 | 없음 — 요청이 한 번만 처리된다 |
| `AccessLogFilter <--` | `200` (거짓) | `401` (실제와 일치) |
| `requestId` MDC | 뒷부분 `[system]` | 전 구간 유지 |

응답은 양쪽 다 401 봉투로 동일하다. **서버 안에서 벌어지는 일만 달라졌고, 그것이 이 단계의 산출물이다.**

`AccessLogFilter`의 상태값 오류와 MDC 유실은 "필터에서 예외가 나가면" 재현되는 구조적 문제이므로 아래 "확인이 필요한 것"에 남긴다.

#### 밟은 것 — `if (token != null)` 가드를 지웠다가 복구했다

3-3에서 `try-catch`를 넣으며 3-1의 `if (token != null)`을 **대체해 버렸다.** 결과는 헤더 없는 모든 요청이 `parseClaimsToken(null)`을 타는 것이다.

```text
jjwt 는 null/빈 문자열에 IllegalArgumentException 을 던진다
IllegalArgumentException 은 JwtException 계층 밖이다 → catch 가 못 잡는다
→ 3-2에서 본 그 화면이 그대로 재현된다 (스택트레이스 + /error 재처리 + 액세스 로그 200)
```

게다가 이건 드문 경로가 아니라 **가장 흔한 요청**이다. 로그인·회원가입·비로그인 사용자의 모든 요청이 여기로 들어온다.

가드를 복구했다. `catch (JwtException | IllegalArgumentException e)`로 넓히는 길도 있었지만 택하지 않았다.

> **토큰이 없는 것은 오류가 아니다.** `permitAll` 엔드포인트에서는 완전히 정상이고, 나머지에서는 `AuthorizationFilter`가 판정할 몫이다. 예외 처리로 표현하면 정상 흐름을 예외로 다루게 되고, 로그에 매 요청 `JWT invalid`가 쌓여 진짜 위조 토큰이 묻힌다.

다만 A안으로 가도 `IllegalArgumentException`이 완전히 배제되는 것은 아니다. `resolveToken`의 `isBlank()` 가드가 막아주고 있을 뿐이고, **그 보장이 두 메서드에 걸쳐 있다.** 나중에 `resolveToken`을 손대는 사람이 깨뜨릴 수 있는 종류의 전제다.

이 실수를 잡아낸 것은 3-4 회귀 표의 **"헤더 없음"** 줄이다. 원래 그걸 잡으라고 있던 줄이 실제로 잡았다.

#### 검증 기록 — 3단계 (실제 요청, 2026-08-31)

```text
정상 토큰                JWT parsed: sub=19                     401  ✅
서명 깨짐(끝 1글자 삭제)  JWT invalid: SignatureException        401  ✅
접두사 안 자름            JWT invalid: MalformedJwtException     401  ✅
만료                     JWT invalid: ExpiredJwtException       401  ✅
헤더 없음                 (token: false), 파싱 로그 0건          401  ✅
소문자 bearer             (token: false), 파싱 로그 0건          401  ✅
POST /api/auth/login      (token: false)                        200  ✅ 회귀 없음

공통  스택트레이스 0건 / Securing GET /error 0건 / AccessLogFilter 상태값이 실제 응답과 일치
```

만료 케이스는 `application.yaml`을 고치고 두 번 재기동하는 대신 **커맨드라인 오버라이드로 8093에 별도 인스턴스**를 띄워 확인했다. TTL은 발급에만 관여하고 검증 경로는 동일하다.

```text
--server.port=8093
--jwt.access-token-expiration=1s
--spring.devtools.livereload.enabled=false   8092 가 35729 를 쥐고 있어 충돌 방지
--logging.file.name=<임시 경로>
```

개발 중인 8092 인스턴스와 저장소 파일을 건드리지 않는다. **설정을 고쳤다 되돌리는 것보다, 고치지 않고 덮어쓰는 쪽이 되돌릴 것을 남기지 않는다.**

#### 확인 과정에서 밟은 것 — 검증 변수가 비어 있었다

3-4 회귀 표 1번이 `(token: false)`로 나왔다. 코드 문제가 아니라 **PowerShell 변수 `$T`가 비어 있었다** (앱을 재기동하며 로그인을 다시 하지 않았다). 로그 두 줄의 조합이 그것을 특정했다.

```text
"Bearer $T"         → (token: false)              $T = "" → substring 결과 "" → isBlank → null
"Bearer Bearer $T"  → MalformedJwtException       substring 결과 "Bearer " → 파싱 시도 → 실패
```

덤으로 `resolveToken`의 `isBlank()` 가드가 실제로 도는 것이 증명됐다. 그게 없었으면 빈 문자열이 파싱으로 넘어가 `IllegalArgumentException`이 났을 것이다.

**요청을 보내기 전에 `$T.Length`를 먼저 본다.** 값을 출력하지 않으면서 "담겨 있는가"를 판정하는 유일한 방법이고, 없으면 코드에 없는 문제를 코드에서 찾게 된다.

### 완료 — JWT 검증 필터 4단계 (DB 조회 + SecurityContext, 2026-08-31)

`sub`로 사용자를 조회해 `SecurityContext`를 채운다. **여기서 인증이 실제로 성립하고, 유효한 토큰을 가진 요청이 200을 받는다.**

```text
4-1  sub → AuthUser 조회 경로 (컨텍스트는 아직 안 채움)
4-2  SecurityContext 채우기          ← 401 이 200 으로 뒤집히는 지점
4-3  컨트롤러가 @AuthenticationPrincipal 로 받는다
4-4  회귀 확인 9건
```

#### 결정 3가지 (구현 전 확정)

**1. `role`은 매 요청 DB에서 읽는다 (토큰 claim에 넣지 않는다)**

| | A. 매 요청 조회 | B. 토큰에 role claim |
|---|---|---|
| 권한 회수 반영 | 즉시 | 최대 30분(TTL) 지연 |
| 탈퇴한 사용자의 토큰 | 거절 | **통과** |
| 요청당 쿼리 | +1 | 0 |

A를 택했다. B의 이점(쿼리 0)은 지금 규모에서 체감되지 않는 반면, "권한을 회수했는데 30분간 유효하다"는 Authorization 단계에서 바로 문제가 된다. 그리고 그 지연을 메우려 TTL을 줄이면 Refresh 호출이 늘고 — Redis를 꺼내고 싶어지는 경로다. 프로젝트 결정상 갈 길이 아니다.

> B가 의미를 갖는 것은 인증 서버와 리소스 서버가 분리되어 매 요청 DB 조회가 불가능할 때다. RS256을 API Gateway 단계로 미룬 것과 같은 판단 자리다.

**이 결정이 실제로 사준 것은 4-4에서 증거로 나왔다** — 삭제된 계정의 유효 토큰이 401을 받는다. B였다면 TTL이 남은 동안 200이었다.

**2. `Authentication` 구현체는 `UsernamePasswordAuthenticationToken`**

이름이 JWT와 안 맞지만 Spring Security 생태계에서 사실상 표준 인증 토큰이다. 커스텀 토큰은 두 번째 인증 방식이 생길 때 가치가 난다.

**3. 컨트롤러는 `@AuthenticationPrincipal`로 받고, Service에는 인자로 넘긴다**

`SecurityContextHolder`를 Service에서 직접 읽지 않는다.

```java
projectService.update(id, request, user.id());   // 시그니처에 드러난다
projectService.update(id, request);              // 숨는다 — 택하지 않음
```

전자는 "이 메서드는 누구의 요청인지에 따라 결과가 다르다"가 시그니처에 보인다. Ownership 검사를 빠뜨렸을 때 리뷰에서 잡히느냐가 여기서 갈린다. Service가 ThreadLocal에 의존하지 않아 단위 테스트도 인자만 넘기면 된다.

#### 구조

```text
JwtAuthenticationFilter → UserService.findAuthUser() → UserMapper.findById() → User
                                     ↓
                          AuthUser(id, role) 로 축소
```

**필터가 Mapper를 직접 부르지 않는다.** `CLAUDE.md`의 계층 규약에서 필터는 컨트롤러보다 바깥이지 Mapper 옆이 아니고, `User`(비밀번호 해시 포함) → `AuthUser` 축소는 Service의 일이다. 회원가입/로그인의 DTO 변환을 Service가 맡은 것과 같은 자리다.

`findById`는 `SELECT ID, ROLE`만 읽는다. 매 요청 도는 쿼리이므로 필요 없는 컬럼(특히 `password`)을 가져오지 않는다.

#### 핵심 3줄과 그 안의 함정 2개

```java
var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + authUser.role().name()));
var authentication = new UsernamePasswordAuthenticationToken(authUser, null, authorities);
SecurityContextHolder.getContext().setAuthentication(authentication);
```

- **3-arg 생성자여야 한다.** 2-arg(`principal, credentials`)는 `isAuthenticated = false`다 — "아직 인증 안 된, 검증해달라는 요청"을 표현하는 생성자이기 때문이다. 그대로 컨텍스트에 넣으면 **유효한 토큰인데도 401**이 나고, 증상이 3단계와 똑같아 파싱을 의심하며 시간을 쓴다
- **`"ROLE_"` 접두사.** `hasRole("USER")`는 내부적으로 `ROLE_USER`를 찾고, `hasAuthority("USER")`는 `USER`를 그대로 찾는다. **틀려도 이번 단계에서는 증상이 없다** — 인가 판정이 "컨텍스트가 채워졌나"만 보기 때문이다. Authorization 단계에 가서 전부 403으로 드러나고, 그때는 이 세 줄을 의심하지 않는다. 넣는 곳(필터)과 쓰는 곳(SecurityConfig / `@PreAuthorize`)이 한 화면에 안 보이는 규약이라 문서에 남긴다
- `credentials = null` — 토큰 문자열을 컨텍스트에 남기지 않는다. 컨텍스트에 담긴 것은 로그·에러 리포트로 새어 나갈 수 있다
- `clearContext()` / `setDetails(...)`는 넣지 않는다. `STATELESS`라 정리는 `SecurityContextHolderFilter`가 하고, details는 읽는 곳이 없다

#### 예외 분류가 갈린 자리

`try` 범위가 DB 호출까지 넓어졌는데, 결과적으로 분류가 맞다.

```text
잘못된 토큰(파싱 실패, 숫자 아닌 sub)  → 삼킨다   → 401   인증 실패다
DB 장애(DataAccessException)          → 안 잡힌다 → 500   서버 오류다
```

DB가 죽었을 때 401을 주면 클라이언트는 "토큰이 잘못됐나" 하며 재로그인을 시도한다. 결정 1에서 "DB가 죽으면 인증도 죽는다"를 A안의 대가로 받아들였고, **그 대가가 어떤 상태 코드로 나타나는지**가 여기서 정해졌다.

`catch (JwtException | IllegalArgumentException e)`로 넓혀 `NumberFormatException`을 수용했다. 3단계에서 "토큰 없음을 예외로 다루지 않는다"며 catch 확대를 거부한 것과 충돌하지 않는다 — **숫자가 아닌 `sub`는 정상 상태가 아니라 실제로 잘못된 토큰**이고, `JWT invalid` 로그 문구도 사실에 맞다.

다만 사정거리는 넓어졌다. `findAuthUser`와 그 아래 MyBatis에서 올라오는 `IllegalArgumentException`도 함께 삼켜져 서버 문제가 401로 위장될 수 있다. 변환을 `try` 앞으로 빼면 좁힐 수 있으나 `claims`를 밖으로 꺼내야 해 중첩이 는다. **지금은 현재 형태로 두고 트레이드오프만 기록한다.**

#### 밟은 것 — Mapper가 `AuthUser`를 반환하게 했다가 기동 실패

4-1에서 `UserMapper.findById`의 반환 타입을 `AuthUser`로 바꾸고 XML에 `resultType="AuthUser"`를 썼다. **애플리케이션이 기동하지 못했다.**

```text
Could not resolve type alias 'AuthUser'
  Cause: ClassNotFoundException: Cannot find class: AuthUser
  → UserMapper.xml 파싱 실패 → SqlSessionFactory 생성 실패 → 기동 중단
```

`type-aliases-package: com.jiralite.backend.domain`이 alias를 등록하는 범위인데 `AuthUser`는 `security/`에 있다. FQCN으로 풀 수도 있었지만 그러지 않았다 — **Mapper가 `security` 패키지를 의존하게 되고**(인증 방식을 바꾸면 Mapper가 따라 바뀐다), `AuthUser`는 record라 기본 생성자가 없어 MyBatis 생성자 자동 매핑에 기대야 한다. Mapper는 `User` 반환으로 되돌리고 축소는 Service가 맡았다.

**이 실행의 마지막 줄이 `BUILD SUCCESSFUL`에 exit code 0이었다.** `bootRun`은 앱이 죽어도 Gradle 태스크로는 성공으로 끝난다.

> 포트 충돌로 앱이 안 뜬 것을 "0건"으로 셀 뻔했던 것과 같다. **`Started BackendApplication`을 직접 확인하지 않으면 기동 실패를 성공으로 읽는다.**

#### 밟은 것 — `claims.getId()`는 `sub`가 아니다

조회에 `claims.getId()`를 썼다. 이것은 **`jti` 클레임**(JWT ID)이고, 우리 토큰은 `jti`를 넣지 않으므로 항상 `null`이다. 바로 윗줄에서는 `claims.getSubject()`로 로그를 찍고 있었다.

이름이 짧고 그럴듯해서 눈에 걸리지 않는다 — `getId()`가 "사용자 id"로 읽히지만 JWT 스펙의 다른 필드다.

#### 밟은 것 — 방어하려던 `null`이 아니었다

없는 사용자를 막으려고 `if (claims.getSubject() != null)`을 넣었다. **`null`일 수 있는 것은 조회 결과다.** `sub`는 우리가 서명해 발급한 값이라 사실상 `null`이 아니고, 정작 삭제된 사용자는 그 가드를 통과해 `findAuthUser` 안에서 NPE가 난다. `NullPointerException`은 `JwtException`이 아니므로 catch를 지나가 3-2의 화면(스택트레이스 + `/error` 재처리)이 재현된다.

`findAuthUser`가 `null`을 반환하고 필터가 분기하는 형태로 고쳤다. 호출자가 필터 하나뿐이라 예외보다 간단하고, **예외로 갔다면 필터가 반드시 잡아야 한다** — 필터에서 던진 예외는 `GlobalExceptionHandler`를 타지 않으므로 `UserNotFoundException`을 만들어도 404가 아니라 500이 된다 (3단계에서 확인한 성질).

#### 검증 기록 — 4단계 (실제 요청, 2026-08-31)

```text
정상 토큰              200   sub=19 → userRole=USER → current user: id=19, role=USER
헤더 없음              401   (token: false), 파싱 없음
서명 깨짐              401   SignatureException
만료                   401   ExpiredJwtException
접두사 안 자름          401   MalformedJwtException
소문자 bearer          401   (token: false), 파싱 없음
숫자 아닌 sub          401   JWT parsed: sub=abc → NumberFormatException
없는 사용자            401   JWT parsed: sub=20 → JWT user not found: sub=20
POST /api/auth/login   200   회귀 없음

공통  스택트레이스 0건 / Securing GET /error 0건 / 액세스 로그 상태값 일치
```

**정상 토큰에서 `Set SecurityContextHolder to anonymous SecurityContext` 줄이 사라졌다.** 1·2단계 검증 기록에 "3·4단계가 뒤집어야 할 줄"로 적어둔 그 줄이고, 여기서 뒤집혔다. 401 요청에서는 그대로 남아 있다.

200이 의도한 동작인지도 본문으로 확인했다 — 빈 껍데기가 아니라 실제 프로젝트 목록이다. 이 프로젝트에서 세 번 배신당한 항목이라 상태 코드만 보고 넘기지 않았다.

`current user` 줄은 `Secured GET /api/projects` **뒤**에 찍히고, 401 요청에서는 나타나지 않는다. **인증 실패가 컨트롤러 앞에서 끝난다**는 뜻이고, 그것을 보장하는 것은 `@AuthenticationPrincipal`이 아니라 `SecurityConfig`의 `anyRequest().authenticated()`다.

#### 검증용 토큰을 만든 방법

만료 / 숫자 아닌 `sub` 두 개는 인스턴스를 재기동하지 않고 **dev secret으로 직접 HS256 서명**해서 만들었다.

```text
header  {"alg":"HS256"}
payload {"sub":"abc", "iat":..., "exp":...}      exp 를 과거로 두면 만료 토큰
sig     HMAC-SHA256(secret, header.payload)      openssl dgst -sha256 -hmac
```

`application.yaml`의 TTL을 고쳤다 되돌리는 것보다 빠르고 되돌릴 것을 남기지 않는다. 다만 **이 방법은 secret을 알아야만 가능하다** — 운영 secret이 랜덤 바이트여야 하는 이유가 여기 있다 (아래 "확인이 필요한 것" 참조).

"없는 사용자"는 일회용 계정(`tmp4to4`)을 만들어 로그인한 뒤 그 행만 삭제하고 같은 토큰을 재사용했다. **Phase 2-A의 "탈퇴한 사용자의 살아있는 토큰" 시나리오와 같으며, 이미 막혀 있음이 확인됐다.**

#### 아직 안 된 것 (혼동하지 않기 위해 기록)

```text
됨      인증 — 이 요청이 누구인지 안다
안 됨   인가 — role 에 따라 다르게 막는 것        Authorization 단계
안 됨   Ownership — 남의 프로젝트를 못 보게 하는 것  Phase 2-A
```

지금은 `USER` 토큰만 있으면 **다른 사람의 프로젝트도 전부 보인다.** `authorities`에 `ROLE_USER`를 넣어뒀지만 읽는 곳이 아직 없고, `projects`에 `owner_id`가 없어 구분할 방법 자체가 없다.

### 완료 — Authorization (Role 기반 접근 제어, 2026-09-01)

`role`에 따라 요청을 다르게 막는다. **여기서 401과 403이 갈라진다.**

```text
1  ADMIN 전용 엔드포인트 1개 (GET /api/admin/users)
2  SecurityConfig 에 hasRole("ADMIN")        ← 200 이 403 으로 뒤집히는 지점
3  AccessDeniedHandler 로 403 응답 형식 통일  ← 403 이 401 로 덮이던 것을 막는다
4  회귀 확인 7건
```

#### ADMIN 계정을 만든 방법 (마이그레이션에 없으므로 여기 기록한다)

```text
login_id = admin   (id = 21)
```

가입 API로 만든 뒤 `UPDATE users SET role = 'ADMIN' WHERE login_id = 'admin'`으로 승격했다. 마이그레이션(`V4`)으로 seed하지 않았다 — **검증용 계정 하나 때문에 고정 비밀번호가 배포에 실려 나가고, 나중에 그 행을 지우는 마이그레이션이 또 필요해진다.** 대신 수동 조작은 흔적이 안 남으므로 이 문서가 유일한 기록이다.

회원가입은 여전히 `UserRole.USER`를 고정으로 넣는다. **가입으로 관리자가 될 수 없다**는 것은 지킬 규칙이지 고칠 제약이 아니다.

#### 결정 — 인가 규칙은 SecurityConfig 한 곳에 쓴다

```java
.requestMatchers(HttpMethod.GET, "/api/admin/**").hasRole("ADMIN")
.anyRequest().authenticated()
```

`@PreAuthorize`(메서드 보안)를 도입하지 않았다. 지금 규칙은 **URL 경로로 갈리므로** 경로 매처가 정확히 그 모양이고, 한 화면에서 전체 정책이 보인다. 로드맵 §Phase 2-A의 "Controller에 권한 검사를 흩뿌리지 않는다"와 같은 자리다. 메서드 보안은 같은 컨트롤러 안에서 대상별로 권한이 갈릴 때 값이 나며, 그 판단은 Ownership에서 한다.

`anyRequest()` **앞에** 두어야 한다. `authorizeHttpRequests`는 첫 매칭에서 끝난다.

관리자 API를 `AuthController`에 붙이지 않고 `AdminUserController`(`/api/admin`)로 가른 이유도 이것이다 — **URL이 곧 정책 단위**가 되어야 위 한 줄이 성립한다.

#### 결정 — Service 메서드 이름에 권한을 섞지 않는다

`UserService.findAll()`이다. `findAdmin()`으로 썼다가 되돌렸다 — 반환하는 것은 전체 사용자이지 관리자 목록이 아니고, **"누가 부를 수 있는가"는 메서드 이름이 아니라 `SecurityConfig`가 표현한다.** 이름에 권한을 담으면 정책이 두 군데로 갈라지고, 나중에 진짜 "ADMIN인 사용자 조회"가 필요할 때 이름이 이미 점유되어 있다.

`UserResponse`도 `SignupResponse`를 재사용하지 않고 새로 만들었다. 필드가 지금 우연히 같을 뿐이고, 공유하면 **관리자 화면의 요구가 가입 응답을 끌고 간다.** SQL(`SELECT`)과 DTO 양쪽에서 `password`를 뺐다 — 가져오지 않은 값은 샐 수 없다.

#### 밟은 것 — 403을 뚫으려고 `permitAll()`을 넣었다

`hasRole("ADMIN")` 자리에 처음 넣은 것은 `permitAll()`이었다. **그 한 줄로 전체 사용자 목록이 무인증 공개가 됐다** — 프로젝트에서 가장 열린 엔드포인트가 관리자 API였다.

`permitAll()`은 "인증을 건너뛴다"이지 "인증을 편하게 한다"가 아니다. 막혀서 나온 401이 정답이었고, 검증하려던 것이 바로 그것이었다.

#### 밟은 것 — 기본 `AccessDeniedHandlerImpl`이 403을 401로 덮었다

`hasRole`을 걸고 USER 토큰으로 호출하니 **403이 아니라 401**이 왔다. 인가 설정을 의심할 자리인데, 로그를 보면 403은 정상적으로 나왔다가 덮인 것이었다.

```text
AccessDeniedHandlerImpl - Responding with 403 status code   인가 판정 정상
AccessLogFilter         - <-- GET /api/admin/users 403      여기까지 403
FilterChainProxy        - Securing GET /error               컨테이너가 재디스패치
AnonymousAuthentication - Set ... anonymous                 /error 에는 헤더가 없다
JwtAuthenticationEntryPoint - Unauthorized: GET /error      401 로 덮어씀
```

기본 핸들러가 `response.sendError(403)`을 부르기 때문이다. `sendError`는 본문을 쓰지 않으므로 서블릿 컨테이너가 `/error`로 ERROR 디스패치를 돌리고, 그 요청에는 `Authorization` 헤더가 없어 `anyRequest().authenticated()`에 걸린다.

**실무에서 가장 나쁜 조합이다** — 프론트는 401을 보고 "만료됐구나" 하며 refresh 후 재시도하고, 다시 401을 받는다. 정작 원인인 "권한 없음"은 응답 어디에도 없다.

`JwtAccessDeniedHandler`를 만들어 `setStatus` + 본문 직접 쓰기로 고쳤다. **본문을 쓰면 응답이 커밋되어 `/error` 디스패치가 일어나지 않는다.** `JwtAuthenticationEntryPoint`가 401에서 이미 피해 간 방식이고, 403 쪽에 그 대응물이 없었을 뿐이다. 두 핸들러는 `exceptionHandling` **같은 블록**에 등록한다 — `.exceptionHandling(...)`을 두 번 부르면 앞 설정을 덮는다.

`error.code`는 `"ACCESS_DENIED"`(Spring 예외 이름)가 아니라 `"FORBIDDEN"`으로 정했다. 나머지 `ErrorResponse` 코드가 프레임워크가 아니라 도메인/HTTP 언어로 쓰여 있다.

> `Securing GET /error` 3건이 로그에 다시 나타났다. 4단계 검증에서 **0건**을 확인 항목으로 못박아둔 지표이고, 인가를 붙이면서 재발한 것을 그 지표가 잡았다.

#### 밟은 것 — Mapper XML 오타는 기동을 통과한다

`CREATED_AT`을 `CREATE_DT` → `CREATE_AT` → `CREATEE_AT`로 세 번 틀렸다. **세 번 모두 컴파일되고 앱도 정상 기동했다.** MyBatis XML은 SQL 문자열이라 Java 컴파일러가 보지 않고, `AuthUser` alias 때(XML 파싱 실패 → 기동 중단)와 달리 **그 요청을 실제로 보내야만** `BadSqlGrammarException`으로 드러난다.

Mapper 변경은 "떴으니 됐다"가 성립하지 않는다. 그리고 컬럼명은 기억이 아니라 `V2__add_users.sql`에서 가져온다.

#### 검증 기록 — Authorization (실제 요청, 2026-09-01)

```text
ADMIN 토큰   GET /api/admin/users    200   사용자 20명, role=ADMIN 1행(id=21)
USER 토큰    GET /api/admin/users    403   FORBIDDEN / 권한이 없습니다.
헤더 없음    GET /api/admin/users    401   UNAUTHORIZED
만료 토큰    GET /api/admin/users    401   ExpiredJwtException
서명 깨짐    GET /api/admin/users    401   인증이 인가보다 먼저다
USER 토큰    GET /api/projects       200   회귀 없음
자격증명 오류 POST /api/auth/login    401   INVALID_CREDENTIALS (permitAll 회귀 없음)

공통  Securing GET /error 0건 / 스택트레이스 0건 / 액세스 로그 상태값 일치
본문  password 문자열 0건 / createdAt null 0건
로그  403 → JwtAccessDeniedHandler "Forbidden"
      401 → JwtAuthenticationEntryPoint "Unauthorized"
```

401과 403이 **다른 코드 · 다른 로그 · 다른 핸들러**로 갈린다. 프론트가 "재로그인"과 "권한 없음"을 구분할 수 있고, 로그만 보고도 어느 쪽이었는지 안다.

**필터의 `"ROLE_" + role`이 여기서 처음 검증됐다.** 4단계에서 넣어두고 읽는 곳이 없어 틀려도 증상이 없던 줄이며, ADMIN 200이 그 짝이 맞음을 증명한다.

검증 토큰은 4단계와 같이 **dev secret으로 직접 HS256 서명**해 만들었다(비밀번호 불필요).

#### 로드맵 §Phase 2 검증 항목 충족 현황

```text
인증되지 않은 요청 → 401              ✅
인증됐지만 권한 없음 → 403            ✅  이번에
ADMIN → 관리자 기능 접근 가능          ✅  이번에
다른 사용자의 Project 접근 → 실패      ❌  Phase 2-A (projects.owner_id 없음)
```

#### 아직 안 된 것

`GET /api/admin/**`만 `hasRole`이 걸려 있다. 관리자 전용 쓰기 API가 생기면 매처를 다시 판단한다. 그리고 **USER 토큰이면 여전히 남의 프로젝트가 전부 보인다** — Ownership은 Phase 2-A다.

### 확정 — Refresh Token 설계 (구현 전, 2026-08-21)

**구현은 Authorization 이후다.** 위 "남은 작업" 참조. 여기서는 결정만 고정한다. Access Token 때 설계를 먼저 확정해두니 구현 중에 흔들리지 않았고, 같은 방식을 따른다.

- **DB에 저장한다 (Stateful).** 저장하지 않고 서명된 JWT를 refresh로 쓰면 테이블은 없어도 되지만 **로그아웃이 불가능하고 탈취 시 만료까지 손쓸 수 없다**
    - 같은 판단을 이미 한 번 했다 — `role`을 토큰에 넣지 않고 매 요청 DB를 조회하기로 한 것, 근거가 "토큰 무효화 문제를 애초에 만들지 않는다"였다. 저장하지 않는 refresh는 그 문제를 다시 만든다
    - Access Token은 수명이 30분이라 못 죽여도 감당되지만, refresh는 수명이 길다. **같은 무상태성이라도 수명에 따라 대가가 다르다**
- **토큰은 JWT가 아니라 `SecureRandom` 256비트 불투명(opaque) 문자열.** Access Token이 JWT인 이유는 서버가 DB 없이 검증하기 위해서인데, refresh는 어차피 DB를 본다. JWT일 이유가 사라진다
    - JWT로 만들면 "payload에 뭘 담지"라는 고민이 생기는데 담을 게 없다. **의미 없는 값이라는 것이 이 토큰의 성질**이고 형태가 그걸 드러내는 편이 낫다
- **DB에는 원문이 아니라 SHA-256 해시를 저장한다.** 원문 저장은 DB 유출 = 전 사용자 세션 탈취다 (비밀번호를 해시로 저장하는 것과 같은 논리)
    - **BCrypt를 쓸 수 없다.** 비밀번호는 `loginId`로 행을 먼저 찾은 뒤 대조하므로 랜덤 salt가 문제되지 않지만, refresh는 쿠키의 토큰 값 하나로 **행을 찾아야 한다.** BCrypt는 같은 입력도 매번 해시가 달라 `WHERE`에 쓸 수 없고, 전부 꺼내 `matches()`를 돌리면 전체 스캔이 된다. SHA-256은 결정적이라 UNIQUE 인덱스로 쓸 수 있다
    - **"SHA-256은 비밀번호에 쓰면 안 된다"와 모순되지 않는다. 차이는 알고리즘이 아니라 입력값의 엔트로피다.** 비밀번호는 사람이 만들어 추측 가능하므로 일부러 느린 해시로 무차별 대입을 비싸게 만든다. refresh는 `SecureRandom` 256비트라 추측 대상이 아니고, 갱신마다 BCrypt에 ~60ms를 쓰는 것은 낭비다
- **회전(Rotation) + 재사용 탐지를 함께 구현한다.** 갱신 시 새 refresh를 발급하고 기존 것을 무효화하며, 이미 사용된 refresh가 다시 오면 탈취로 보고 해당 사용자의 토큰을 일괄 무효화한다
    - **회전만 하고 탐지를 안 하면 상태가 이상해진다** — 탈취자가 먼저 갱신하면 정당한 사용자가 조용히 튕기고, 사용자는 다시 로그인하고, 탈취는 계속되며, 서버는 그 사건을 본 적이 없다. 둘은 세트다
    - 탐지 방식은 **`family_id`** (로그인 1회 = 1 family). 사고 시 family 전체를 무효화하면 되므로 `replaced_by` 체인을 거슬러 오를 필요가 없다
    - "회전 없이 만료까지 재사용"으로 시작해 나중에 붙이는 길은 택하지 않았다. 스키마와 흐름을 다시 짜야 하고, 이건 미래 대비용 추상화가 아니라 **이 기능의 본체**다
- **로그아웃을 함께 구현한다.** 저장하기로 한 이상 거의 공짜로 따라온다 — 저장된 refresh 무효화 + 쿠키 삭제(`Max-Age=0`)
    - **이미 발급된 Access Token은 최대 30분간 살아있다.** 무상태 검증의 대가이며 없앨 수 없다. 다만 `role`을 매 요청 DB에서 읽으므로 계정 삭제/권한 강등은 즉시 반영된다
- **쿠키 속성** — `HttpOnly` 필수(JS가 읽으면 쿠키에 담은 의미가 없다), `Path=/api/auth/refresh`로 스코프 축소, `Max-Age`는 refresh 만료와 일치
    - → **5단계에서 `Path=/api/auth` 로 넓히기로 했다** (2026-09-22). `/api/auth/logout` 에 쿠키가 붙어야 DB 무효화가 가능하다. 아래 "결정 — 로그아웃 경로와 쿠키 `Path`" 참조
    - `Secure`는 운영 필수지만 개발 `localhost`는 http라 켜면 쿠키가 붙지 않는다. **환경별 분리가 필요하며, Swagger 노출 / `UserMapper` 로그 레벨 / `JWT_SECRET`과 같은 프로파일 묶음**이다
    - **CORS와 SameSite는 다른 기준으로 판단한다** — `localhost:5173`과 `localhost:8092`는 CORS 기준으로는 다른 Origin(포트가 다르다)이지만 SameSite는 포트를 보지 않으므로 **같은 Site**다. 개발에서 `SameSite=Lax`로 동작하는 이유가 이것이다. 모르면 원인을 못 찾는다
- **`WebConfig`에 `allowCredentials(true)`가 필요하다.** 없으면 브라우저가 쿠키를 싣지 않는다. 프론트는 `withCredentials: true`
    - **`allowCredentials(true)`와 `allowedOrigins("*")`는 공존할 수 없다** (스프링이 기동 시 예외). 현재 Origin이 명시돼 있어 문제없지만, 나중에 누가 `*`로 바꾸면 그때 터진다
- **CSRF — 쿠키를 택한 대가.** 브라우저가 쿠키를 자동으로 붙이므로 공격자 사이트가 `POST /api/auth/refresh`를 유발할 수 있다
    - refresh 자체는 피해가 제한적이다. **새 Access Token은 응답 body로 나가고 CORS가 다른 Origin의 응답 읽기를 막는다.** 공격자가 할 수 있는 건 강제 회전 정도다
    - **로그아웃은 다르다.** CSRF로 호출되면 강제 로그아웃이라는 실제 피해가 있다. `SameSite` + `Path`로 어디까지 막히고 무엇이 남는지 구현 시점에 정리한다
- **만료된 행 정리(스케줄러)는 범위 밖.** TODO
- **프론트의 동시 갱신 문제는 인지하되 이번 범위 밖.** 여러 요청이 동시에 401을 받으면 refresh를 동시에 여러 번 호출하고, 회전 때문에 서로를 무효화한다. 프론트에서 refresh 호출을 하나로 묶어야 한다 (Part B) → **2026-09-22 Phase 4 프론트 작업에서 구현(single-flight). "프론트 — 로그인과 백엔드 기능 화면" 참조**

### 완료 — Refresh Token 1단계 (V4 Migration, 2026-09-01)

위 설계를 스키마로 고정한다. **이 단계에서 Java 코드는 한 줄도 쓰지 않는다.**

```text
1  V4 Migration — refresh_tokens 테이블 + TTL 설정 키    ✅ 완료
     ↓
2  로그인이 refresh 를 발급하고 쿠키로 내린다             ✅ 완료 (실제 요청 검증 완료)
     ↓
3  POST /api/auth/refresh — 검증 → 새 Access + 회전       🔁 진행 중 (3-1 완료)
     3-1  체인 통과 + 쿠키 수신 확인                        ✅ 완료 (실제 요청 검증 완료)
     3-2  조회 + 살아있음 판정                             ✅ 완료 (실제 요청 검증 완료)
     3-3  회전 (used_at + 새 행 + 새 쿠키)                  "만료 → 401 → 갱신 → 재시도"가 성립하는 지점
     ↓
4  재사용 탐지 (family 일괄 무효화)
     ↓
5  로그아웃 (무효화 + 쿠키 삭제)
```

2단계를 먼저 끝내는 이유는 Access Token 때 로그인을 1·2단계로 쪼갠 것과 같다 — **쿠키가 브라우저에 붙는 것을 확인하기 전에는 3단계가 항상 401이고, 원인이 갱신 로직인지 쿠키 속성인지 구분할 수 없다.**

#### 스키마

```text
refresh_tokens
  id           BIGSERIAL PK
  user_id      BIGINT NOT NULL  → users(id) ON DELETE CASCADE
  token_hash   CHAR(64) NOT NULL UNIQUE      SHA-256 hex
  family_id    UUID NOT NULL                 로그인 1회 = 1 family
  expires_at   TIMESTAMP NOT NULL
  used_at      TIMESTAMP                     정상 회전으로 소진됨
  revoked_at   TIMESTAMP                     재사용 탐지 / 로그아웃으로 무효화됨
  created_at   TIMESTAMP NOT NULL DEFAULT NOW()
```

`token_hash`가 UNIQUE 인덱스인 것이 설계의 SHA-256 결정을 그대로 드러낸다 — **쿠키 값 하나로 행을 찾아야 하므로** 결정적 해시가 필요했다. BCrypt였다면 이 `WHERE`가 성립하지 않는다.

#### 결정 — `used_at` 과 `revoked_at` 을 나눈다

무효화를 행 삭제로 표현하지 않는다. **삭제하면 4단계를 만들 수 없다** — 이미 쓴 토큰이 다시 왔을 때 "쓴 적 있는 토큰"과 "존재한 적 없는 토큰"이 둘 다 "행 없음"이 되어 구분되지 않는다. 전자는 탈취 신호이고 후자는 쓰레기 값인데 대응이 다르다.

두 컬럼으로 나눈 이유는 **폐기 사유가 두 가지**이고 각각 다른 단계에서 읽히기 때문이다.

```text
used_at      3단계가 쓰고  →  4단계가 읽는다 (재사용 탐지)
revoked_at   4·5단계가 쓰고 →  3단계가 읽는다 (무효화된 토큰 거절)
```

하나로 합치면 "정상적으로 소진된 것인가, 사고로 죽은 것인가"를 사후 조사에서 답할 수 없다. 재사용 탐지를 만드는 이유의 절반이 그 답을 갖는 것이다.

살아있는 토큰의 정의는 이후 모든 쿼리의 기준이 된다.

```sql
used_at IS NULL AND revoked_at IS NULL AND expires_at > NOW()
```

#### 결정 — 시각 컬럼은 `TIMESTAMP` (타임존 없음), 대신 만료 판단은 SQL 에서만

처음 `TIMESTAMPTZ`로 작성했다. 의미상으로는 그쪽이 정확하다 — `expires_at`은 "이 절대 시각 이후로 무효"이고, `TIMESTAMP`는 타임존이 없어 서버 시간대가 바뀌면 같은 값이 다른 순간을 가리킨다.

그럼에도 `TIMESTAMP`로 통일했다. 기존 세 테이블(`projects` / `tasks` / `users`)의 `created_at`이 모두 `timestamp without time zone`이고, 도메인 필드가 전부 `LocalDateTime`이다. **`timestamptz` 컬럼을 `LocalDateTime`으로 읽으면 드라이버가 JVM 기본 시간대로 변환하므로, 타입만 바꾸고 도메인을 그대로 두면 `TIMESTAMPTZ`의 이점이 그 지점에서 잘린다.** 이점을 살리려면 도메인을 `OffsetDateTime`으로 옮겨야 하는데, 이 테이블 하나 때문에 할 일은 아니다.

**대가는 규칙으로 막는다 — 만료 비교를 Java 가 아니라 SQL 의 `NOW()` 로만 한다.** 양쪽이 모두 DB 기준이 되어 타임존 변환이 개입할 자리가 없어진다. `LocalDateTime.now()`와 비교하는 순간 이 결정은 깨진다. 마이그레이션 파일 주석에도 남겼다.

> 기존 테이블까지 전부 `TIMESTAMPTZ`로 옮기는 선택지도 있었으나 Phase 범위 밖이다.

`CHAR(64)`는 SHA-256을 **hex** 로 저장하는 전제다. 2단계 구현에서 Base64(44자)로 인코딩하면 맞지 않는다.

#### 검증 기록 — V4 (2026-09-01)

```text
Flyway   Migrating schema "public" to version "4 - add refresh tokens"
         Successfully applied 1 migration, now at version v4
         flyway_schema_history 4건 전부 success = t
기동     Started BackendApplication 확인 (BUILD SUCCESSFUL 만 보고 넘기지 않는다)
구조     \d refresh_tokens — 컬럼 8개, 시각 4개 모두 timestamp without time zone
         UNIQUE(token_hash) / family_id / user_id 인덱스, FK ON DELETE CASCADE
CASCADE  트랜잭션 안에서 사용자 + 토큰 INSERT → 사용자 DELETE → 토큰 0건 → ROLLBACK
```

**CASCADE 를 실제로 확인했다.** 삭제된 계정의 refresh 가 DB 에 남지 않는다 — JWT 검증 필터 4단계에서 access 쪽을 확인한 것의 짝이다.

조회 계획이 Seq Scan 으로 잡히는 것은 테이블이 비어 있기 때문이며, 행이 쌓이면 `token_hash` UNIQUE 인덱스를 탄다.

#### 아직 안 된 것

`auth.refresh-token-expiration: 14d`를 `application.yaml`에 넣었으나 **읽는 클래스가 아직 없다.** 2단계에서 `JwtProperties`와 같은 `@ConfigurationProperties`로 바인딩한다 (`Duration`이 `14d`를 그대로 파싱한다). `jwt:` 아래에 두지 않은 이유는 refresh 가 JWT 가 아니기 때문이다.

> 2026-09-02에 `AuthProperties`로 바인딩하며 닫혔다. 아래 "완료 — Refresh Token 2단계" 참조.

### 완료 — Refresh Token 2단계 (발급 + 쿠키, 2026-09-02)

**로그인이 refresh 를 발급해 DB 에 저장하고 HttpOnly 쿠키로 내린다. 갱신(`/api/auth/refresh`)은 3단계이므로 만들지 않았다.**

이 단계의 목적은 기능이 아니라 **쿠키가 실제로 나가는 것을 확정하는 것**이다. 이게 확인되기 전에 3단계를 만들면 401 이 났을 때 원인이 갱신 로직인지 쿠키 속성인지 갈라진다. 로그인을 1·2단계로 쪼갠 것과 같은 판단이다.

```text
config/AuthProperties          @ConfigurationProperties(prefix = "auth")
                               refreshTokenExpiration(Duration) + 중첩 Cookie(secure)
domain/RefreshToken            V4 테이블 8개 컬럼에 대응하는 plain class
mapper/RefreshTokenMapper      insert 하나만. @Param 2개(token, ttlSeconds)
  + RefreshTokenMapper.xml     expires_at = NOW() + #{ttlSeconds} * INTERVAL '1 second'
security/RefreshTokenProvider  createToken() / hash()
service/RefreshTokenService    issue(userId) → 원문 반환
dto/LoginResult                accessToken + refresh 원문 (서비스 반환용, 응답 아님)
service/UserService.login()    반환 LoginResponse → LoginResult, 발급 2줄 추가
controller/AuthController      HttpServletResponse 파라미터 + ResponseCookie
config/SecurityConfig          allowCredentials false → true, CSRF 주석 재판단
```

#### 결정 — 원문과 해시가 갈라지는 지점을 타입이 아니라 이름으로 지킨다

원문도 해시도 `String` 이라 **컴파일러가 둘을 구분하지 못한다.** 실제로 구현 중 `setTokenHash(rawToken)` 으로 원문을 그대로 저장한 상태가 한 번 만들어졌고, 컴파일도 통과하고 로그인도 200 이었다. DB 가 털려도 안전하게 하려고 만든 구조가 정확히 그 반대가 되어 있었다.

값 객체(`RawToken` / `TokenHash`)로 타입을 나누는 길도 있으나 이 프로젝트 규모에서는 과하다고 보고, 대신 **이름으로 드러나게** 했다.

```text
지역 변수      rawToken          "원문"이라고 읽힌다
도메인 필드    tokenHash         "해시"라고 읽힌다
setTokenHash(rawToken)           읽으면 문장 자체가 이상하다
```

리뷰에서 이 한 줄이 걸린 것이 이름 덕분이었다. **타입으로 못 막는 자리는 이름이 유일한 방어선이다.**

#### 결정 — `LoginResult` 를 새로 만든다 (이름에 `Response` 를 쓰지 않는다)

refresh 원문을 `LoginResponse` 에 넣으면 응답 body 로 나가고, 그러면 JS 가 읽을 수 있어 `HttpOnly` 로 만든 의미가 사라진다.

지금까지 이 프로젝트의 DTO 는 `Request → Service → Response` 였다. 서비스가 반환한 것을 컨트롤러가 그대로 내보냈다 — **두 경계가 같았기 때문에** 타입 하나로 충분했다. 이번에 처음 갈라진다.

```text
서비스 → 컨트롤러     accessToken + refresh 원문        LoginResult
컨트롤러 → 클라이언트  accessToken (body)
                      refresh 원문 (Set-Cookie 헤더)    LoginResponse + 쿠키
```

이름을 `LoginTokenResponse` 같은 것으로 두면 언젠가 누군가 컨트롤러에서 그대로 `ApiResponse.success(...)` 에 넣는다. 이름이 그래도 된다고 말하기 때문이다. `InvalidCredentialsException` 을 하나로 유지한 것과 같은 판단 — 규칙이 아니라 구조로 막는다.

부수 효과로 **`UserService` 가 `LoginResponse` 를 더 이상 참조하지 않는다.** 응답 조립이 컨트롤러로 옮겨갔다.

#### 결정 — 쿠키 조립은 컨트롤러에 인라인, 추출은 5단계에서

`ResponseEntity` 로 헤더를 붙이는 길도 있으나, 이 프로젝트의 컨트롤러는 전부 `ApiResponse<T>` 를 직접 반환한다. 하나만 `ResponseEntity` 로 감싸면 봉투를 만드는 방식이 두 벌이 된다 (CORS 를 `CorsConfigurationSource` 하나로 합친 것과 같은 기준). `HttpServletResponse` 를 파라미터로 받는 쪽을 택했고, springdoc 이 서블릿 타입 파라미터를 무시하므로 Swagger 문서도 더러워지지 않는다.

`AuthProperties` 를 컨트롤러가 주입받게 되는 것이 걸리지만 사용처가 한 곳뿐이라 별도 팩토리는 과하다. **5단계 로그아웃이 같은 속성으로 삭제 쿠키(`Max-Age=0`)를 만들어야 할 때가 추출할 자리다** — `Path` 하나만 달라도 삭제가 먹지 않으므로 그때는 한 곳에 모여 있어야 한다. `ProjectService` 를 interface 로 나누지 않은 것과 같은 기준.

#### 재판단 — CSRF (설계에서 예고한 자리)

`SecurityConfig` 의 CSRF 주석에 *"Refresh Token 을 HttpOnly 쿠키로 넣는 순간 이 전제가 깨진다 — 그때 재판단할 것"* 이라고 남겨두었고, 이번이 그 시점이다. **기존 근거("쿠키를 쓰지 않으므로 CSRF 표적이 아니다")는 실제로 깨졌다.**

그럼에도 `disable` 을 유지한다. 근거를 주석에 갱신했다.

```text
1  쿠키가 실리는 경로가 Path=/api/auth/refresh 하나뿐이다
   다른 모든 API 는 여전히 Authorization 헤더로만 인증한다
2  SameSite=Lax 가 크로스사이트 POST 에 쿠키를 싣지 않는다
3  강제로 refresh 가 불려도 새 Access Token 은 응답 body 로 나가고
   CORS 가 다른 Origin 의 응답 읽기를 막는다 — 피해 상한이 강제 회전이다
```

**다시 볼 시점은 5단계(로그아웃)다.** CSRF 로 호출되면 강제 로그아웃이라는 실제 피해가 생긴다. 주석에도 그 시점을 명시했다.

주석을 갱신하지 않으면 다음에 읽는 사람이 또 "아직 그때가 아니네"로 읽는다. **재판단의 결론보다 재판단했다는 사실을 남기는 것이 요지다.**

#### 검증 기록 — 2단계 (실제 요청, 2026-09-02)

8093 포트에 별도 인스턴스를 띄워 확인했다. 개발 중인 8092 는 건드리지 않았다.

```text
[정상]
POST /api/auth/login              200                                            OK
  body                            accessToken 만. refresh 문자열 없음             OK
  Set-Cookie                      refreshToken=... (43자)
                                  Path=/api/auth/refresh
                                  Max-Age=1209600  Expires=2026-09-16
                                  HttpOnly / SameSite=Lax / Secure 없음           OK

[DB]
token_hash                        64자, ^[0-9a-f]{64}$ 통과                       OK
expires_at - created_at           정확히 14 days  ← NOW() + INTERVAL 동작         OK
used_at / revoked_at              둘 다 NULL                                      OK
두 번 로그인                       family_id / token_hash 모두 다름                OK
원문으로 조회                      0건 (평문이 저장되지 않았다)                     OK

[원문 ↔ 해시 대조]  ← 3단계 조회의 전제
쿠키 원문을 밖에서 sha256sum       82c16a99...f24a
DB 의 token_hash                  82c16a99...f24a   완전 일치                     OK

[실패]
틀린 비밀번호                      401 INVALID_CREDENTIALS, Set-Cookie 없음        OK
없는 아이디                        401                                            OK
실패 2회 전후 행 수                4 → 4  (발급이 검증 뒤에 있다는 증거)            OK

[로그]
발급된 원문 2개를 직접 검색        0건                                            OK
평문 비밀번호 / JWT(eyJ)           0건                                            OK
Started BackendApplication         1건 (부재 확인의 대조군)                        OK

[회귀]
GET /api/projects 토큰 있음/없음   200 / 401                                      OK
OPTIONS 프리플라이트               Access-Control-Allow-Credentials: true          OK
```

**원문과 해시를 밖에서 직접 대조한 것이 이번 검증의 핵심이다.** 쿠키로 받은 43자를 `sha256sum` 에 넣은 값이 DB 의 `token_hash` 와 완전히 일치했다. 3단계의 `WHERE token_hash = ?` 가 성립한다는 것을 코드가 아니라 값으로 확인했다.

#### 검증하지 못한 것 — 브라우저 왕복

**`Set-Cookie` 헤더 발급까지만 검증했다. 브라우저가 이 쿠키를 저장하고 되돌려 보내는지는 확인하지 못했다.**

```text
curl      Path 규칙을 스스로 적용하지 않는다 (헤더를 볼 뿐이다)
Swagger   8092/8093 same-origin 이라 CORS 를 타지 않는다
          allowCredentials(true) 가 실제로 필요한지 여기서는 드러나지 않는다
```

`Path=/api/auth/refresh` 가 의도대로 동작하는지는 **3단계에서 `@CookieValue` 가 값을 받는 순간** 드러나고, CORS 쪽은 프론트(5173)에서 `withCredentials` 로 요청할 때 드러난다(Part B). 지금은 "설정은 했고 검증은 미뤘다"로 남긴다.

#### 확인된 것 둘 (예상과 달랐던 것 포함)

**MyBatis 의 UUID 처리가 그냥 됐다.** `java.util.UUID` 를 `uuid` 컬럼에 넣을 때 캐스팅이 필요할 것으로 예상했으나 필요 없었다. SQL 로그에 `476b803b-...(UUID)` 로 찍힌다 — MyBatis 가 `ObjectTypeHandler` 로 넘기고 PostgreSQL 드라이버가 `setObject(UUID)` 를 네이티브로 받는다. **예상되는 함정이라도 미리 캐스트를 넣지 않은 것이 맞았다** — 넣었다면 이유를 모르는 캐스트가 영구히 남았을 것이다.

**`token_hash` 가 DEBUG 로그에 남는다.** `com.jiralite.backend: DEBUG` 에 새 매퍼가 걸려 SQL 파라미터로 4건 찍혔다. 원문이 아니라 해시라 그것만으로 인증할 수는 없다(서버는 들어온 원문을 해싱해 대조한다). 다만 `UserMapper: INFO` 정책과 나란히 놓고 판단할 자리다. **3단계 조회를 디버깅할 때까지는 DEBUG 로 두고, 3단계가 끝나면 INFO 로 내린다.**

#### 다음 (3단계)

```text
POST /api/auth/refresh
  @CookieValue 로 원문 수신 → hash() → WHERE token_hash = ?
  살아있는지 판정: used_at IS NULL AND revoked_at IS NULL AND expires_at > NOW()
  새 Access + 새 refresh 발급, 기존 행 used_at 기록 (회전)
  family_id 를 물려받는다 ← issue() 시그니처가 갈라지는 지점
  UPDATE + INSERT 가 함께 도므로 @Transactional 이 여기서 붙는다
```

**"만료 → 401 → 갱신 → 재시도"가 성립하는 것이 3단계다.** Refresh Token 을 Authorization 뒤로 민 이유가 여기서 회수된다.

### 완료 — Refresh Token 3-1 (체인 통과 + 쿠키 수신, 2026-09-08)

3단계를 다시 셋으로 쪼갰다. 지금까지와 같은 이유다 — 401 이 났을 때 원인이 **체인에 막힌 것 / 쿠키가 안 실린 것 / 조회가 틀린 것** 으로 갈라지지 않게 한다. 앞의 두 개는 증상이 거의 같아서 특히 구분해둘 값이 있었다.

```text
3-1  체인 통과 + 쿠키 수신 확인                    ✅ 완료
3-2  조회 + 살아있음 판정 (200 / 401 만 가른다)      ✅ 완료
3-3  회전 (used_at + 새 행 + 새 쿠키)              ← 다음
```

**이 단계에서 조회 · 판정 · 발급은 하지 않는다.** 쿠키 원문이 서버 손에 들어온 사실만 로그로 남기고 200 을 반환한다.

```text
SecurityConfig    POST /api/auth/refresh permitAll 한 줄
AuthController    @CookieValue 로 원문 수신 → 로그 → ApiResponse<Void>
```

반환을 `ApiResponse<Void>`(`data: null`) 로 둔 것은 로그인 1단계와 같은 패턴이다. 3-3 에서 손댈 곳은 반환 타입뿐이고 버릴 코드가 없다.

#### 결정 — permitAll 인 이유

`authenticated()` 로 두면 **만료된 Access Token 으로는 refresh 를 부를 수 없다.** 갱신이 필요한 바로 그 상황에서 갱신이 막히는, 자기 자신을 잠그는 구조가 된다.

그리고 이 엔드포인트의 인증 수단은 `Authorization` 헤더가 아니라 **쿠키의 refresh 토큰**이고, 필터 체인은 그 쿠키를 볼 줄 모른다. 여기서 `permitAll` 은 "아무나 써도 된다"가 아니라 **"이 엔드포인트의 인증은 필터 체인이 아니라 핸들러가 직접 한다"** 는 선언이다. `login` 이 `permitAll` 인 것과 같은 성질이다.

매처는 `signup` / `login` 과 같이 `POST` 한정으로 뒀다. 그 결과 `GET /api/auth/refresh` 는 매처에 걸리지 않고 `anyRequest().authenticated()` 로 떨어져 **405 가 아니라 401** 이 난다. 메서드를 잘못 부른 것이 인증 오류로 보이는 자리라 기록해둔다.

#### 확인 — JWT 검증 필터는 permitAll 경로에서도 돈다

3단계에서 **"예외를 삼킨다"** 고 결정한 것이 여기서 값을 했다. 같은 만료 토큰이 한쪽에서는 401 을 만들고 다른 쪽은 통과한다.

```text
[만료 토큰으로 GET /api/projects]
JWT invalid: ExpiredJwtException
→ 401 UNAUTHORIZED                              출발점

[같은 만료 토큰 헤더 + 쿠키로 POST /api/auth/refresh]
JWT filter: POST /api/auth/refresh (token: true)
JWT invalid: ExpiredJwtException                 필터는 실패했지만
Secured POST /api/auth/refresh                   예외를 삼켰으니 통과
refresh cookie received: length=43
→ 200
```

**필터가 예외를 던지는 구조였다면 갱신 요청 자체가 401 이 되어 이 기능이 성립할 수 없었다.** 3단계에서 `filterChain.doFilter` 를 `try` 밖에 둔 것, 만료를 따로 잡지 않은 것이 모두 이 지점을 위한 결정이었다.

#### 해결 — 쿠키가 없으면 400 이 아니라 500 이 났다

검증 1 번(쿠키 없이 호출)이 **예상과 달랐다.** `permitAll` 은 정상 동작했고 컨트롤러까지 도달했으나 응답이 500 이었다.

```text
ERROR GlobalExceptionHandler - Unhandled exception
org.springframework.web.bind.MissingRequestCookieException:
    Required cookie 'refreshToken' for method parameter type String is not present
<-- POST /api/auth/refresh 500 (15ms)
```

`@CookieValue` 는 기본이 필수이고, 쿠키가 없을 때 Spring 이 던지는 `MissingRequestCookieException` 을 받는 핸들러가 없어 **`@ExceptionHandler(Exception.class)` 가 잡아 500** 이 됐다.

왜 문제인가:

- **클라이언트 잘못인데 서버 오류라고 답한다.** 500 은 "우리가 고장났다"는 뜻이고, Observability 단계에서 에러율을 집계하면 정상적인 클라이언트 실수가 서버 장애로 카운트된다. `AccessLogFilter` 가 상태 코드를 틀리게 남기는 문제와 같은 종류의 오염이다
- **정상 경로마다 스택트레이스 130 줄이 ERROR 로 쌓인다.** 만료된 세션으로 갱신을 시도하는 것은 흔한 정상 경로다

**대응: `@CookieValue(required = false)` + 도메인 예외 → 401 / `INVALID_REFRESH_TOKEN`.**

`MissingRequestCookieException` 을 핸들러에서 직접 잡지 않은 이유가 두 가지다.

- **"쿠키가 없다"는 판단은 인증 판단이다.** 그 예외는 Spring 이 파라미터 바인딩에 실패했다는 전송 계층의 사실이고, 그것을 401 로 매핑하면 인증 정책이 프레임워크의 바인딩 규칙에 얹힌다. `CLAUDE.md` 의 `Domain Exception → GlobalExceptionHandler` 패턴이 피하려는 것이고, 컨트롤러에서 `ResponseStatusException` 을 던지지 않기로 한 것과 같은 기준이다
- **3-2 에서 핸들러가 두 개가 된다.** 3-2 에는 해시 불일치 / 만료 / 이미 사용됨 세 실패가 더 생기고 그것들은 반드시 도메인 예외다. 같은 코드를 두 핸들러가 각각 조립하면 문구를 한쪽만 고치는 사고가 난다

#### 결정 — `InvalidCredentialsException` 을 재사용하지 않는다

둘 다 401 이지만 **다른 사건**이다. 판단 기준은 상태 코드가 같은지가 아니라 **클라이언트가 다르게 행동하는지**다.

```text
INVALID_CREDENTIALS      로그인 폼에 "아이디/비밀번호를 확인하세요" 표시. 사용자가 다시 입력한다
INVALID_REFRESH_TOKEN    조용히 토큰 버리고 로그인 화면으로. 사용자가 입력할 게 없다
```

합치면 **갱신 실패 시 로그인 화면에 "비밀번호가 틀렸습니다"가 뜬다.** 사용자는 아무것도 입력한 적이 없다. `error.code` 를 둔 이유가 상태 코드만으로 부족해서인데, 다른 사건에 같은 값을 쓰면 코드가 일을 안 한다.

기존 생성자가 `loginId` 를 받아 `log.warn("Login failed: {}", ...)` 로 찍는 것도 걸린다. 쿠키가 없으면 **누가 요청했는지조차 모르므로** `null` 을 넘겨야 하고, 로그인 실패를 세던 지표에 갱신 실패가 섞인다.

반대로 **refresh 흐름 안의 실패 네 가지는 의도적으로 합친다.**

```text
쿠키 없음 / 해시 불일치 / 만료됨 / 이미 사용됨
    → 전부 InvalidRefreshTokenException → INVALID_REFRESH_TOKEN
```

넷을 구분해 응답하면 공격자에게 "이 토큰은 존재하지만 만료됐다"를 알려준다. 로그인에서 "아이디 없음"과 "비밀번호 틀림"을 합친 것과 같은 판단이다 — **서버 로그에서는 구분하고 응답에서는 합친다.** 그래서 예외 생성자가 `String reason` 을 받는다.

#### 검증 기록 — 3-1 (실제 요청, 2026-09-08)

```text
[1]  쿠키 없이 POST /refresh                     401  INVALID_REFRESH_TOKEN
[1b] 쿠키 없이 + 만료 Access 헤더                 401  INVALID_REFRESH_TOKEN
[2]  쿠키만으로 POST /refresh                    200  length=43
[3]  같은 쿠키 자로 POST /login                   요청에 Cookie 헤더 없음
[4]  만료 Access 헤더 + 쿠키                      200
[5]  유효 Access 헤더 + 쿠키                      200
```

수정 전 [1] 은 500 이었다. 수정 후 로그:

```text
WARN  GlobalExceptionHandler - Refresh failed: cookie missing
INFO  AccessLogFilter        - <-- POST /api/auth/refresh 401 (7ms)
```

ERROR + 130 줄이 **WARN 한 줄**로 바뀌었다. `AccessLogFilter` 의 상태 코드도 401 로 맞다 — 예외가 Advice 에서 잡혀 응답이 정상 완료되므로, 필터에서 예외가 새면 틀린 값이 남는 문제에 해당하지 않는다. `cookie missing` 은 로그에만 남고 응답에는 없다.

**hashPrefix 3 중 일치.** 3-2 의 `WHERE token_hash = ?` 가 성립함을 코드가 아니라 값으로 확인했다.

```text
서버 로그         hashPrefix=b5476b534bd31e50
밖에서 sha256sum  b5476b534bd31e503b4b2aa9bb04a2ff9e2066b4f57e1c601792c79a22184f75
DB (id=7)         b5476b534bd31e503b4b2aa9bb04a2ff9e2066b4f57e1c601792c79a22184f75
```

**[3] 으로 2단계에서 미뤄둔 항목이 닫혔다.** `curl` 이 쿠키 자를 쓸 때 `Path` 를 지키므로, `-b` 로 `/api/auth/login` 을 불러도 `Cookie` 헤더가 실리지 않는 것을 확인했다. `Path=/api/auth/refresh` 가 의도대로 동작한다.

**[1b] 는 추가로 본 조합이다.** 만료 토큰이 헤더에 있어도 실패 사유는 쿠키다. 로그에 `JWT invalid: ExpiredJwtException` → `Refresh failed: cookie missing` 순서로 찍혀, refresh 가 헤더를 인증 수단으로 보지 않는다는 것이 두 줄로 드러난다.

#### 3-2 에서 옮길 임시 배선 둘

- **컨트롤러의 `RefreshTokenProvider` 주입.** 3-1 검증용이다. 컨트롤러가 "refresh 는 SHA-256 으로 해싱해 저장한다"는 보안 세부를 아는 것은 계층상 맞지 않고, 3-2 에서 조회가 서비스로 들어가면 쓸 일이 없어진다
- **컨트롤러의 null 검사.** 3-2 에서 `rotate(rawToken)` 이 생기면 null 도 "살아있지 않은 토큰"의 한 경우로 서비스가 함께 판정해야 한다. 실패 네 가지가 한 곳에 모여야 응답이 갈라지지 않는다

쿠키 조립 인라인을 "5단계에 추출"로 못박아둔 것과 같은 관리다. 시점을 적어두지 않으면 지워지지 않는다.

### 확정 — 만료 판정의 위치 (3-2 구현 전, 2026-09-08)

**판정은 Java, 시계 비교만 SQL.** V4 마이그레이션 주석의 "만료 판단은 Java 가 아니라 SQL 의 NOW() 로만 한다"를 지키면서, 4단계가 필요로 하는 구분을 남기는 형태다.

```text
SQL 이 하는 것    WHERE token_hash = ? 로 행을 찾고
                 (expires_at <= NOW()) AS expired 로 시계 비교 하나만 계산한다

Java 가 하는 것   행 없음 / revoked / used / expired 네 갈래 판정과 사유 기록
```

`WHERE` 에 살아있음 조건을 전부 넣지 않는 이유는 1단계 스키마 결정과 같다 — **"쓴 적 있는 토큰"과 "존재한 적 없는 토큰"이 둘 다 행 없음이 되면 4단계 재사용 탐지를 만들 수 없다.**

#### 왜 시계 비교만 SQL 인가 (실측)

```text
DB 세션(psql)의 now()     2026-09-08 07:50:38 +00   UTC
DB 에 저장된 expires_at    2026-09-22 16:14:46       KST
OS 벽시계                 2026-09-08 16:50:39       KST
```

`TIMESTAMP`(타임존 없음)에 저장된 값은 **그 자체로 절대 시각이 아니다.** "어느 타임존에서 쓴 값인가"를 알아야 의미가 생기고, 그 정보는 컬럼에 없다. 위 값은 JDBC 세션의 타임존(JVM 기본값 = KST)으로 쓰였고, `psql`(UTC)에서 같은 `NOW()` 가 9시간 다르게 보이는 것이 그 증거다.

Java 의 `LocalDateTime.now()` 로 비교하면 **저장은 DB 시계, 비교는 JVM 시계**가 된다. 지금 맞는 것은 두 타임존이 우연히 같기 때문이고 보장이 아니다. **JVM 타임존이 바뀌면 9시간 어긋나며, 리눅스 컨테이너의 기본이 UTC 라 그 상황은 예외적이지 않다.** 증상이 예외가 아니라 "토큰이 9시간 더 살아있음"이라 조용히 틀린다.

`NOW()` 로 비교하면 저장과 비교가 같은 커넥션의 같은 타임존을 쓰므로 이 문제가 구조적으로 생기지 않는다.

#### 이 선택으로 잃는 것

일반적으로는 Java 판정이 낫다 — 규칙이 서비스 한 곳에 모이고, `Clock` 을 주입하면 DB 없이 만료를 테스트할 수 있다. 여기서 그 이점을 일부 포기한다.

다만 손실은 크지 않다. **네 갈래 중 셋은 그대로 Java 에 있고, 네 번째도 판정 자체는 Java 가 한다** — DB 에는 "지금이 만료 시각을 넘었나"만 묻는다. 단위 테스트도 `expired` 플래그를 세팅해 네 갈래 분기를 그대로 검증할 수 있고, 테스트하지 못하게 되는 것은 시계 비교 하나인데 그것은 원래 DB 의 일이다.

**근본 해법은 `TIMESTAMPTZ` 이며 이번 범위가 아니다.** 아래 "확인이 필요한 것" 참조.

### 완료 — Refresh Token 3-2 (조회 + 살아있음 판정, 2026-09-09)

**쿠키의 원문을 해싱해 행을 찾고, 살아있는지 판정해 200 / 401 만 가른다.** 발급과 회전은 3-3 이므로 하지 않았다.

```text
RefreshToken            expired 필드 (DB 계산값 수신용, 원시형 boolean → isExpired())
RefreshTokenMapper      findByTokenHash(@Param("tokenHash") String)
RefreshTokenMapper.xml  WHERE token_hash = ? + (expires_at <= NOW()) AS expired
RefreshTokenService     findLiving(String rawToken) → RefreshToken
AuthController          findLiving 호출 한 줄. 3-1 임시 배선 제거
```

`findLiving` 의 반환형을 `RefreshToken` 으로 둔 것은 3-3 이 `id`(→`used_at` 기록) / `familyId`(→물려받기) / `userId`(→새 Access 의 `sub`) 를 전부 여기서 받기 때문이다. 3-3 의 `rotate()` 는 이 메서드를 **감싸기만** 하면 되고 버릴 코드가 없다. 로그인을 1·2단계로 쪼갠 것과 같은 배치다.

#### 구현을 둘로 쪼갰다 (A → B)

```text
A  배선 + 서비스 정리   → 조회 SQL 이 실제로 도는 것을 확인
B  판정 네 갈래         → 검증 7 개
```

`findLiving` 은 A 이전까지 **아무도 호출하지 않는 죽은 코드**였다. MyBatis 의 statement 바인딩은 컴파일로 잡히지 않고 첫 호출에서 터지므로, 판정을 얹기 전에 조회가 도는 것부터 확정했다. 실제로 A 에서 `Invalid bound statement` 가 나지 않는 것을 확인한 뒤 B 를 얹었다.

#### 판정 순서

```text
rawToken == null              throw ("cookie missing")
row == null                   throw ("not found")
row.getRevokedAt() != null    throw ("revoked")
row.getUsedAt()   != null     throw ("already used")
row.isExpired()               throw ("expired")
return row
```

**`used` 를 `expired` 보다 먼저 본다.** 이미 쓴 토큰이 만료까지 됐으면 둘 다 참인데, `expired` 로 기록되면 4단계가 읽을 탈취 신호가 덮여 사라진다. 이 순서는 **4단계의 입력을 만드는 결정**이다.

전부 `InvalidRefreshTokenException` 이고 사유 문자열만 다르다. **서비스에서 실패마다 로그를 찍지 않는다** — 핸들러가 이미 `Refresh failed: {reason}` 으로 찍으므로, 서비스에서 또 찍으면 같은 사건이 두 줄 남고 실패 건수가 두 배가 된다. **예외를 던지는 것이 곧 기록이다.**

#### 하지 않은 것 — 재사용 대응

`already used` 를 만들면 그 자리에서 family 일괄 무효화를 하고 싶어진다. **4단계다.** 지금 하면

- `UPDATE` 가 생겨 `@Transactional` 이 필요해지고 3-2 가 읽기 전용 판정이 아니게 된다
- 4단계 검증에서 무효화가 3-2 에서 온 것인지 4단계에서 온 것인지 원인이 갈라진다
- **회전(3-3)이 없어 `used_at` 이 찍히는 정상 경로가 존재하지 않는다.** `psql` 로 손으로 만든 상태에서만 도는 코드가 되고 진짜 재사용 시나리오로는 검증할 수 없다

#### 검증 기록 — 3-2 (실제 요청, 2026-09-09)

```text
[1] 정상 쿠키                     200   Total: 1
[2] 쿠키 없이                     401   cookie missing
[3] 아무 문자열                    401   not found  (Total: 0)
[4] psql 로 used_at 설정           401   already used
[5] psql 로 revoked_at 설정        401   revoked
[6] psql 로 expires_at 과거        401   expired
[7] 다른 사용자의 유효한 토큰        200
```

**응답이 완전히 동일하다.** 2~6 이 모두 아래 한 가지이며, 다른 것은 서버 로그의 사유뿐이다. 3-1 에서 정한 "응답은 합치고 로그에서만 구분한다"가 값으로 확인됐다.

```json
{"success":false,"data":null,"error":{"code":"INVALID_REFRESH_TOKEN","message":"다시 로그인해 주세요."}}
```

**계획에 없던 조합 하나를 추가로 확인했다 — 판정 순서.** `used_at` 과 과거 `expires_at` 을 동시에 만들어 호출했다.

```text
Refresh failed: already used     ← expired 가 아니다
```

순서 결정이 코드에 들어간 이상 그것 자체가 검증 대상이었다. 틀렸다면 4단계가 읽을 신호가 사라지는데 증상이 없어 발견되지 않는다.

**A 에서 미뤄둔 `expired` 매핑이 [6] 으로 닫혔다.** `(expires_at <= NOW()) AS expired` 가 `boolean expired` 에 매핑되지 않았다면 항상 `false` 라 만료 토큰이 200 을 받았을 것이다. `map-underscore-to-camel-case` 가 **계산 컬럼 별칭에도 적용된다**는 확인이며, "시계 비교만 SQL" 결정(위 "확정 — 만료 판정의 위치")이 실제로 성립한다.

**해시 3 중 일치 (A 단계).** 로그인 INSERT 파라미터 / 밖에서 `sha256sum` / refresh SELECT 파라미터가 같은 값이었다. `CHAR(64)` 의 트레일링 공백이 `=` 비교를 깨지 않는 것도 `Total: 1` 로 확인됐다.

**[7] 이 200 인 것은 정상이다.** refresh 는 `Authorization` 헤더를 보지 않으므로 "요청자"라는 개념이 없고 **토큰이 곧 신원**이다. 3-3 에서 새 Access 의 `sub` 는 `row.getUserId()` 에서 나오므로 토큰 주인의 것이 발급된다.

#### 구현 중 걸렸던 것 (같은 실수 반복 방지)

- **Mapper XML 의 `id` 는 메서드 이름과 같아야 한다.** `id="select"` 로 두어 `Invalid bound statement (not found)` 가 났다. `insert` 는 메서드명이 `insert` 라 우연히 맞아 있었다
- **조회에 원문을 넘기면 영원히 `null`.** DB 에 있는 것은 해시다. 파라미터 이름이 `tokenHash` 인 것이 이미 무엇을 넣어야 하는지 말하고 있었다
- **조회 결과 객체의 `toString()` 은 원문이 아니다.** 재정의하지 않았으므로 `RefreshToken@1a2b3c4d` 가 나온다
- **"해싱을 한 번만"을 지역변수로 고칠 때 기존 `hash()` 호출을 지우지 않아 해시를 두 번 걸었다.** `hash(hash(원문))` 으로 조회해 정상 쿠키도 0 건이 됐다. 횟수가 문제가 아니라 **로그와 조회가 같은 값을 쓰는 것이 코드에서 보여야 한다**는 것이 요점이었다
- **로그의 `length` 에 `tokenHash.length()` 를 넣어 항상 64 가 찍혔다.** SHA-256 hex 길이는 상수이므로 정보가 0 이다. 보려던 것은 쿠키 원문 길이(43)이고, 그것이 "쿠키가 온전히 왔다"의 관측 수단이다

#### 다음 (3-3)

```text
findLiving 으로 살아있는 행을 얻는다 (그대로 재사용)
  ↓
기존 행에 used_at 기록 (회전)
  ↓
새 refresh 발급 — family_id 를 물려받는다 ← issue() 시그니처가 갈라지는 지점
  ↓
새 Access Token (sub = row.getUserId())
  ↓
새 refresh 쿠키 재설정 + 반환 타입을 ApiResponse<LoginResponse> 로
```

`UPDATE` + `INSERT` 가 함께 도므로 **`@Transactional` 이 여기서 붙는다.** 한쪽만 성공하면 사용자가 조용히 로그아웃되거나(UPDATE 만) 옛 토큰이 계속 산다(INSERT 만).

`markUsed` 를 `WHERE id = ? AND used_at IS NULL` 로 두고 갱신된 행 수를 확인할지도 3-3 에서 정한다 — 동시 갱신 두 건 중 하나만 성공하게 만드는 한 줄이다(프론트의 동시 갱신 문제 자체는 Part B 범위). → **채택했다. 아래 "진행 중 — Refresh Token 3-3-A" 참조.**

### 완료 — Refresh Token 3-3-A (옛 행 무효화, 2026-09-16 ~ 09-18)

3-3 을 다시 셋으로 쪼갰다. 3-1·3-2 와 같은 기준이다 — 갱신이 실패했을 때 원인이 **UPDATE 가 안 돌았다 / 새 쿠키가 안 나갔다 / Access 가 틀렸다** 로 갈라지지 않게 한다.

```text
3-3-A  markUsed — 옛 행 무효화 (UPDATE 하나)                     ✅ 완료 (2026-09-18, [1]~[4] + race 검증)
3-3-B  새 refresh 발급 + family 물려받기 + @Transactional + 쿠키 재설정    ✅ 완료 (2026-09-18)
3-3-C  새 Access Token + 반환 타입 + 전체 시나리오 회귀
```

**A 가 끝나면 갱신할 때마다 사용자가 로그아웃된다.** 옛 토큰은 죽었고 새 토큰은 아직 없기 때문이며, 의도한 중간 상태다. 이 순서인 이유가 둘이다.

- **`used_at` 이 찍히는 정상 경로가 처음 생긴다.** 3-2 에서 만든 `already used` 갈래는 `psql` 로 손으로 만들어야만 도달할 수 있었다. A 가 끝나면 실제 요청으로 도달한다
- **A 에서 보는 그 "조용한 로그아웃"이 B 에서 `@Transactional` 을 붙이는 이유 그 자체다.** UPDATE 만 성공한 상태를 문서로 읽는 것과 직접 보는 것은 다르다

#### 결정 — `WHERE id = ? AND used_at IS NULL` (3-2 에서 미뤄둔 항목)

`findLiving` 이 방금 `used_at IS NULL` 을 확인했는데 또 거는 이유는 **확인과 갱신 사이에 틈이 있기 때문**이다.

```text
요청 1  findLiving 통과 (used_at 은 NULL)
요청 2  findLiving 통과 (아직 NULL — 요청 1 이 UPDATE 하기 전)
요청 1  UPDATE
요청 2  UPDATE        ← 조건이 없으면 이것도 성공한다
```

조건이 없으면 **한 토큰으로 두 번 갱신된다.** 회전이 일회용을 보장한다는 전제가 깨지고, 4단계가 읽을 재사용 신호도 생기지 않는다.

조건을 걸면 검사와 갱신이 **한 문장 안에서** 일어나 DB 가 하나만 통과시킨다. `findLiving` 의 검사는 사용자에게 사유를 알려주기 위한 것이고, **일회용의 진짜 보장은 이 `WHERE` 한 줄이다.** 애플리케이션 코드로는 막을 수 없는 종류다.

그 결과 `markUsed` 는 **갱신된 행 수를 반환해야 의미가 생긴다.** `void` 로 두면 0 행이어도 조용히 지나가 조건을 건 것 자체가 무의미해진다.

#### 결정 — 실패 사유를 `already used` 와 `already used (race)` 로 나눈다

응답은 여전히 `401 / INVALID_REFRESH_TOKEN` 하나다. 3-1 에서 세운 **"응답은 합치고 로그에서만 구분한다"** 를 그대로 따른다. 나누는 것은 로그뿐이고, 기준은 **4단계가 둘을 다르게 해석해야 하는가**다.

```text
findLiving 에서 걸림    조회 시점에 이미 죽어 있었다 — 시간차가 있다.  탈취 의심 ↑
markUsed 에서 0 행       조회 후 경합에서 졌다 — 밀리초 단위.          동시 갱신 가능성 ↑
```

4단계에서 재사용을 탈취 신호로 해석할 때 오탐을 줄일 단서가 된다. 지금은 읽는 곳이 없지만, 나중에 합치기는 쉽고 이미 지나간 사건을 되살릴 수는 없다.

#### 결정 — `rotate(rawToken)` 으로 감싼다 (컨트롤러는 한 줄)

```text
A안   컨트롤러가 findLiving 으로 row 를 받고 → row.getId() 로 markUsed 호출
B안   RefreshTokenService.rotate(rawToken) 안에서 둘을 부른다        ← 채택
```

A안이면 **컨트롤러가 "회전은 조회 후 `used_at` 을 찍는 것"이라는 절차를 알게 된다.** 3-1 의 `RefreshTokenProvider` 주입을 "보안 세부를 컨트롤러가 아는 것은 계층상 맞지 않다"며 3-2 에서 걷어낸 것과 같은 종류다.

결정적인 것은 트랜잭션이다. B 에서 `@Transactional` 이 붙어야 할 자리가 `findLiving + markUsed + issue` 를 감싸는 메서드인데, **그게 컨트롤러라면 붙일 곳이 없다.**

`markUsed` 는 `private` 로 내린다. `rotate()` 밖에서 `used_at` 만 찍는 것은 "토큰을 죽이되 새 것을 안 주는" 상태를 만드는 일이라 의미 있는 연산이 아니다. `findLiving` 은 `public` 으로 남긴다 — 4단계(재사용 탐지)와 5단계(로그아웃)가 조회를 필요로 한다.

**자기 호출 함정은 이 구조에 해당하지 않는다.** 경계는 바깥에서 들어오는 진입점(`rotate()`)에 한 번만 걸리면 되고, 내부의 `markUsed` 는 이미 열린 트랜잭션을 물려받는다. `markUsed` 에 따로 `@Transactional` 을 붙이는 것이 오히려 경계를 흐린다.

#### A 에서는 `@Transactional` 을 붙이지 않는다

쓰기가 `UPDATE` 하나뿐이고 단일 문장은 DB 가 이미 원자적으로 처리한다. 붙일 자리는 `INSERT` 가 합류하는 B 다. **지금 붙이면 B 에서 "이게 실제로 도는지" 확인할 기준선이 사라진다.**

#### 밟은 것 — `#{id}` 의 `#` 을 빠뜨렸다

```text
WHERE id = {id}        MyBatis 가 파라미터로 보지 않는다. 글자 그대로 SQL 에 실린다
WHERE id = #{id}
```

**기동은 통과한다.** MyBatis 는 XML 안의 SQL 문자열을 파싱하지 않으므로 첫 호출에서만 터진다. Authorization 단계의 "Mapper XML 오타는 기동을 통과한다", 3-2 의 `id="select"` 와 같은 계열이고, 아직 호출자가 없어 조용했다.

`parameterType="Long"` 도 함께 지웠다. `@Param("id")` 를 붙이면 MyBatis 가 Map 으로 감싸므로 선언과 실제가 어긋나고, 같은 XML 의 다른 두 statement 도 쓰지 않는다. **틀린 값을 말하는 선언이라 지우는 편이 정확하다.**

#### 밟은 것 — 서비스 `markUsed` 가 `int` 를 반환했다

0 행이면 예외를 던지므로 **`return` 에 도달하면 값은 언제나 1** 이다. 호출자가 분기할 여지가 없는데 반환형이 "확인할 것이 있다"고 말한다.

```text
Mapper.markUsed    int     DB 가 몇 행을 갱신했는지는 사실이다. 유지
Service.markUsed   void    판정이 끝난 뒤이므로 돌려줄 것이 없다
```

`findLiving` 이 `RefreshToken` 을 반환하는 것과 대비된다 — 그것은 3-3-B·C 가 실제로 쓸 값(`id` / `familyId` / `userId`)이라 반환형이 일을 한다.

#### 현재 상태 — 배선이 남았다 (다음 작업)

```text
RefreshTokenMapper.markUsed        ✅ int markUsed(@Param("id") Long id)
RefreshTokenMapper.xml             ✅ <update id="markUsed"> — NOW() + 조건부 WHERE
RefreshTokenService.markUsed       ✅ 0 행이면 already used (race)
rotate(rawToken) + 컨트롤러 배선    ✅ 완료 (2026-09-18)
```

**지금 `markUsed` 는 아무도 부르지 않는 죽은 코드다.** 3-2 를 A(배선 + 조회가 실제로 도는 것 확인) → B(판정) 로 쪼갠 것과 같은 상황이고, 위 `#{id}` 오타가 그 판단이 옳았다는 증거다 — 실행하기 전에는 드러나지 않았다.

```text
RefreshTokenService   public void rotate(String rawToken)
                          RefreshToken row = findLiving(rawToken);
                          markUsed(row.getId());
                      ← B 에서 issue(row.getUserId(), row.getFamilyId()) 가 여기 붙는다
                      markUsed 를 private 로 내린다

AuthController        refreshTokenService.rotate(refreshToken);   findLiving 호출을 대체
```

`rotate()` 의 반환형은 A 에서 `void` 로 둔다. **B 에서 반드시 바뀌지만**(새 refresh 원문 + `userId`), 지금 반환할 값이 존재하지 않는데 타입만 먼저 만드는 것은 선행 구현이다.

#### 배선 후 확인할 것 ([1]~[4] 수행 완료)

```text
[1] 정상 쿠키로 갱신        200 + psql 로 used_at 찍힘 + 로그의 UPDATE 파라미터에 id
[2] 같은 쿠키로 재호출      401  already used
    ★ 3-2 에서 psql 로 만들어야 했던 상태에 처음으로 실제 경로로 도달한다
[3] psql 로 used_at 을 미리 채우고 갱신   401  already used   (race 가 아니다)
[4] 회귀 — 로그인 후 새 쿠키로는 정상 동작
```

`#{id}` 수정이 실제로 도는 것을 확인하는 것이 [1] 의 절반이다.

**`already used (race)` 경로는 진짜 경합 없이는 도달하기 어렵다.** 코드가 존재한다는 것까지만 확인하고 도달하지 못했다는 사실을 남기는 것이 정직한 기록이다. 굳이 본다면 `findLiving` 과 `markUsed` 사이에 디버거로 멈춰두고 다른 요청을 보내는 방법이 있다.

#### 검증 기록 — 3-3-A 배선 (실제 요청, Swagger, 2026-09-18)

```text
11:14:32  login     INSERT 18번 행 (user 19, hash cae5c3d53b17ac88…)                200
[1] 11:14:40  refresh   lookup hashPrefix=cae5c3d53b17ac88
                        markUsed Parameters: 18(Long) → Updates: 1                    200
                        psql: 18번 행 used_at = 11:14:40.049949
[2] 11:14:44  refresh   같은 hashPrefix, findByTokenHash Total: 1
                        Refresh failed: already used  (race 아님, UPDATE 미실행)       401
    11:14:48  refresh   [2] 와 동일                                                   401

11:19:36  login     INSERT 19번 행 (hash 207a7edaeaab5cd7…)                           200
          DB 툴(auto-commit 꺼짐) 에서 UPDATE used_at — 커밋하지 않은 채 방치
[race] 11:20:12  refresh   findLiving 통과 (미커밋 변경은 안 보임, READ COMMITTED)
                           markUsed Parameters: 19(Long) → 행 락 대기 (pg_stat_activity: pid 60 blocked_by 36)
       11:21:59  DB 툴 COMMIT → UPDATE 재개, WHERE 재평가 → Updates: 0
                           Refresh failed: already used (race)                        401 (107007ms)
[3] 11:23:04  refresh   같은 쿠키, 커밋된 used_at → findLiving 에서 걸림
                        Refresh failed: already used  (race 아님, UPDATE 미실행)       401
[4] 11:25:58  login     INSERT 20번 행 (hash ef21d5044e9f64df…)                    200
    11:26:00  refresh   markUsed Parameters: 20(Long) → Updates: 1                 200
```

```text
검증 요약   [1] 200 + used_at   [2] 401 already used   [3] 401 already used   [4] 200   race 401 already used (race)
```

- **`#{id}` 수정이 실제로 도는 것을 확인했다.** `WHERE id = ?` + `18(Long)` 바인딩
- **[2] 에서 `markUsed` 의 UPDATE 가 아예 나가지 않았다.** `findLiving` 사전 검사가 먼저 걸렀다 — 사유 전달(`findLiving`)과 일회용 보장(조건부 `WHERE`)의 역할 분리가 로그로 드러난다
- **3-2 에서 psql 로만 도달하던 `already used` 갈래에 처음으로 실제 경로로 도달했다**
- 처음 테스트에서 "안 되는 것 같다"고 느낀 원인은 컨트롤러가 여전히 `findLiving` 을 부르고 있던 것 — 서비스에 `rotate()` 를 만들고 호출부를 바꾸지 않았다. 16·17번 행의 `used_at` 이 `NULL` 인 것이 그 흔적이다
- 응답 body 만으로는 판정하지 않았다. 다섯 실패가 같은 봉투이므로 `hashPrefix` 일치 + 로그 사유로 판정했다
- **`already used (race)` 에 실제로 도달했다 — 의도하지 않은 경로로.** DB 툴의 auto-commit 이 꺼져 있어 `used_at` UPDATE 가 트랜잭션 안에 남았고, 그것이 디버거 대신 "확인과 갱신 사이의 틈"을 만들었다
  - `findLiving` 은 미커밋 값을 보지 못해 통과했다 (READ COMMITTED)
  - 앱의 UPDATE 는 행 락을 기다렸고, 커밋 후 PostgreSQL 이 **WHERE 를 최신 커밋 값으로 재평가**해 0 행이 됐다
  - "일회용의 진짜 보장은 조건부 `WHERE` 한 줄이다"가 실제 동작으로 증명됐다. 조건이 없었다면 이 요청은 200 이었다
- **밟은 것 — 커밋 안 된 트랜잭션이 요청을 107초 붙잡았다.** Swagger 는 무한 로딩으로 보였다. 락 대기는 앱 로그에 아무것도 남기지 않으므로 `pg_stat_activity` / `pg_blocking_pids()` 로 찾았다
- **밟은 것 — `used_at` (11:08:05) 이 `created_at` (11:19:36) 보다 이르다.** PostgreSQL 의 `NOW()` 는 문장 시각이 아니라 **트랜잭션 시작 시각**이고, 그 DB 툴 트랜잭션은 11:08 부터 열려 있었다. 수동 조작으로 생긴 데이터 이상이며 앱 코드의 문제는 아니다 — 앱은 요청마다 짧은 트랜잭션이라 차이가 없다

#### 정리 — Swagger 설명 (완료)

`summary` 를 3-3-A 로 바꾸고 "현재 구현 범위" 문단에 **한 번 성공하면 기존 쿠키가 즉시 무효가 되어 재호출은 401** 이라는 사실을 적었다. Swagger 의 `refreshToken` 입력칸은 비워 둔다는 안내도 추가했다(브라우저가 JS 의 `Cookie` 헤더 설정을 막아 값을 넣어도 전송되지 않는다 — 이번 검증 중 실제로 헷갈린 지점).

**함께 고친 것 — 텍스트 블록 들여쓰기.** 실패 문단의 첫 줄이 0열에 붙어 있었다. 자바 텍스트 블록은 **가장 덜 들여쓴 줄을 기준으로** 공통 공백을 걷어내므로, 그 한 줄 때문에 나머지 모든 줄이 20칸 들여쓰기를 그대로 달고 나갔다. Swagger 는 description 을 Markdown 으로 렌더링하고 4칸 이상 들여쓴 줄은 코드 블록이 된다.

전체 정리(반환 타입 / 새 Access Token)는 3-3-C 에서 한다.

### 완료 — Refresh Token 3-3-B (새 refresh 발급 + family 물려받기, 2026-09-18)

```text
1  issue() 분리 — public issue(userId) → private issue(userId, familyId)    ✅
2  rotate() 가 issue(row.getUserId(), row.getFamilyId()) 를 부르고 원문 반환   ✅
4  컨트롤러 쿠키 재설정 — addRefreshTokenCookie() 로 login / refresh 공용    ✅ 완료 (검증 완료)
   → 검증 중 500 발견: family_id 가 null 로 읽힌다                          ✅ 해결 (UuidTypeHandler)
3  @Transactional (NOW() 일치 + 롤백 실험 "있을 때" 칸)                       ✅ 완료
```

3 과 4 의 순서를 바꿨다. 쿠키가 연결돼 있어야 롤백 실험에서 "없이 / 있을 때" 의 차이를 "같은 쿠키로 재호출 → 401 / 200" 으로 비교할 수 있다.

#### 결정 — `issue` 시그니처는 public(userId) + private(userId, familyId)

"family 는 로그인에서 태어난다"는 규칙을 `RefreshTokenService` 안에 가둔다. `familyId` 를 매개변수로만 받게 하면 `UserService` 가 family 개념을 알게 되고(3-2 에서 `RefreshTokenProvider` 를 컨트롤러에서 걷어낸 것과 같은 누수), `null` 이면 새로 만드는 방식은 호출부에서 의미가 안 보인다. `UserService.login` 은 수정 없이 그대로 동작한다.

`rotate()` 반환형은 `String`(새 원문) 하나다. `userId` 는 3-3-C 의 새 Access 에서 처음 필요하므로 지금 record 를 만들지 않는다 — 3-3-A 의 "반환할 값이 없는데 타입부터 만들지 않는다"와 같은 기준.

#### 밟은 것 — 원문을 두 번 만들고 저장하지 않은 쪽을 반환했다

본문을 private 로 **옮기는 대신 복사**해서 `createToken()` 이 public / private 양쪽에 남았다. DB 에는 `hash(B)`, 쿠키에는 `A` — 로그인은 200 이고 쿠키도 붙지만 첫 refresh 부터 항상 `not found`. 실행 전 리뷰에서 잡았다. **생성·해싱·저장·반환은 한 메서드에서 한 번에** 일어나야 한다.

#### 밟은 것 — MyBatis 가 `family_id` 를 조용히 null 로 읽는다 (검증 중 발견, 2026-09-18)

curl 로 login → refresh 시 첫 refresh 가 **500**:

```text
markUsed  23(Long) → Updates: 1
insert    Parameters: 26(Long), 8dbfe8…(String), null, 1209600(Long)     ← familyId = null
PSQLException: null value in column "family_id" violates not-null constraint
  Failing row contains (24, …)   ← 시퀀스만 소비. DB 에서 id 22·24 가 비어 있는 흔적
```

**MyBatis 3.5.17 에는 `UUID` TypeHandler 가 없다** (jar 확인, 핸들러 45 개 중 없음).

```text
쓰기  #{familyId}      핸들러 없으면 setObject 로 넘기고 PG 드라이버가 네이티브로 받는다 → 동작
읽기  자동 매핑        필드 타입의 핸들러가 없으면 그 컬럼을 건너뛴다
                       autoMappingUnknownColumnBehavior 기본값 NONE → 경고도 없다
```

- 2단계 기록의 "UUID 처리가 그냥 됐다"는 **쓰기 방향만** 확인한 것이었다. 읽기도 된다고 가정한 것이 함정
- **3-2 부터 `familyId` 는 계속 null 이었다.** 읽는 코드가 3-3-B 에서 처음 생겨 드러났다
- SELECT 로그에는 `family_id` 가 컬럼 목록에 있다 — SQL 이 아니라 **객체 매핑 단계**에서 버려져 SQL 로그로는 보이지 않는다
- 같은 행의 `user_id` 는 `26(Long)` 으로 정상 — `Long` 은 핸들러가 있고 `UUID` 는 없다. 컬럼 하나만 빠진 것이 원인을 가리켰다
- `DataIntegrityViolationException` 은 catch-all 로 떨어져 500 + 스택트레이스. 조용히 삼키지 않은 덕에 원인을 찾았다

**조용한 로그아웃이 실제 장애로 재현됐다.** `@Transactional` 이 없어 UPDATE 는 커밋되고 INSERT 만 실패했다. 바로 다음 요청(16:16:07.607)은 `already used` 401 — 사용자는 아무 잘못 없이 로그아웃된다. 3단계 롤백 실험의 "없이" 칸이 임시 `throw` 없이 진짜 장애로 채워졌다.

수정 방향 — **A + WARNING 채택** (2026-09-18, 사용자 결정):

```text
A  BaseTypeHandler<UUID> 구현 + mybatis.type-handlers-package 등록     전 매퍼 양방향 해결
B  findByTokenHash 에만 resultMap + typeHandler                         다음 UUID 조회(4단계)에서 다시 밟음
C  도메인 familyId 를 String 으로                                        타입 안전성 상실
+  auto-mapping-unknown-column-behavior: WARNING                        조용한 누락 자체를 드러낸다
```

검증 계정: `rotatetest01` (user_id 26) — curl 테스트용으로 생성.

#### 해결 — `UuidTypeHandler` + WARNING (2026-09-18)

```text
typehandler/UuidTypeHandler   BaseTypeHandler<UUID>
                              쓰기 ps.setObject(i, uuid) / 읽기 getObject(col, UUID.class) × 3
application.yaml              mybatis.type-handlers-package: com.jiralite.backend.typehandler
                              mybatis.configuration.auto-mapping-unknown-column-behavior: warning
```

순서를 **WARNING 먼저 → 핸들러**로 뒀다. 핸들러를 먼저 넣으면 경고가 뜰 일이 없어 설정이 누락을 잡는지 확인할 기회가 사라진다. 단, **WARNING 이 잡는 것은 "핸들러가 없다"이지 "핸들러가 틀렸다"가 아니다** — 빈 본문 핸들러를 등록하면 null 인데 경고도 사라진다. 그래서 본문을 채운 뒤에 등록했다.

`type-handlers-package` 는 starter 속성이라 `mybatis` 바로 아래에 둔다. `configuration` 아래에 넣으면 에러 없이 무시된다.

#### 검증 기록 — 3-3-B 회전 (curl, `rotatetest01`, 2026-09-18 17:07)

```text
login        200  Set-Cookie bvUQcwCN…                  → 27
refresh 1    200  Set-Cookie sekR-fSo…                  27 used → 28
refresh 2    200  Set-Cookie v01pk8su…                  28 used → 29
refresh 3    200  Set-Cookie prHUAzWN…                  29 used → 30
쿠키 저장소  refreshToken 1 개 (Path 일치 → 덮어쓰기)
옛 쿠키(login 시점) 재사용    401  already used
그 직후 현재 쿠키             200  30 used → 31    ← 4단계에서 401 로 바뀌어야 할 지점
```

- 27~31 모두 **같은 `family_id`** (`943b5044…`), 맨 위 행만 `used_at` NULL
- **옛 쿠키 재사용 후에도 family 가 살아 있다.** 지금은 재사용을 거절만 하고 family 를 죽이지 않는다 — 4단계(재사용 탐지)의 검증 기준이 이 200 → 401 이다
- **`NOW()` 기준선 (트랜잭션 없음):** 29 `used_at` 17:07:52.351796 / 30 `created_at` 17:07:52.354980 — 3ms 차이. 두 문장이 각자 자기 트랜잭션에서 `NOW()` 를 읽는다. `@Transactional` 후 이 둘이 **정확히 같아져야** 한다

#### 검증 기록 — `@Transactional` ① NOW() 일치 (curl, 2026-09-18 17:11)

`rotate()` 한 곳에만 `org.springframework.transaction.annotation.Transactional`. `markUsed` / private `issue` 에는 붙이지 않았다.

```text
old_id | used_at                     | new_id | created_at                  | same
    33 | 17:11:23.899934             |     34 | 17:11:23.899934             | t     ← @Transactional
    32 | 17:11:23.853074             |     33 | 17:11:23.853074             | t     ← @Transactional
    30 | 17:08:01.287958             |     31 | 17:08:01.290450             | f     ← 붙이기 전
```

**로그를 뒤지지 않고 값으로** 한 트랜잭션을 증명했다. `NOW()` 는 트랜잭션 시작 시각이므로 UPDATE 와 INSERT 가 같은 트랜잭션에 있을 때만 같다. 3-3-A 의 DB 툴 사건(`used_at` 이 `created_at` 보다 11 분 이른 행)에서 밟은 성질이 여기서 증거가 됐다.

#### 검증 기록 — `@Transactional` ② 롤백 실험 (curl, 2026-09-18 17:14~17:15)

`rotate()` 의 `issue(...)` 다음에 임시 `throw new RuntimeException("rollback test")`.

```text
17:14:24  login     35 INSERT                                               200
          refresh   markUsed(35) + issue INSERT(36) → throw                 500
                    35 used_at NULL (UPDATE 롤백) / 36 없음 (INSERT 롤백) / 쿠키 변화 없음
          (throw 제거, 재시작)
17:15:20  refresh   같은 쿠키(35) → 35 used + 37 INSERT, used_at = created_at  200
```

| | `@Transactional` 없이 (UUID 버그, 16:16) | 있을 때 (17:14) |
|---|---|---|
| 옛 행 `used_at` | 찍힘 (커밋) | **NULL (롤백)** |
| 새 행 | 없음 (INSERT 자체가 실패) | **없음 (롤백)** |
| 같은 쿠키로 재호출 | **401 already used** — 조용한 로그아웃 | **200** |

- "없이" 칸은 임시 `throw` 가 아니라 **진짜 장애**(family_id null)로 채워졌다
- **시퀀스는 롤백되지 않는다.** 36 은 번호만 소비됐다 — 동시성을 위한 설계이며 PK 의 빈 번호는 버그가 아니다
- **밟을 뻔한 것 — 되돌릴 때 `issue()` 가 두 번 남는다.** 실험 코드가 `String newToken = issue(...)` + `if (true) throw` + `return issue(...)` 였다. `if` 만 지우면 refresh 한 번에 두 행이 INSERT 되고 첫 행은 원문을 아무도 모르는 고아 행이 된다(에러 없이 200). `return issue(...)` 한 줄로 되돌렸고, 17:15 검증에서 **새 행이 37 하나뿐**임을 확인했다

#### 정리 — Swagger 설명 (3-3-B)

`summary` 를 3-3-B 로, 설명에 회전 동작(매 호출 새 쿠키 / 옛 쿠키 401 / 실패 시 한 트랜잭션으로 롤백)을 적었다. Access Token 미발급(3-3-C), 재사용 탐지 부재(4단계)를 범위로 명시했다.

#### 3-3-B 완료 (2026-09-18)

```text
issue() 분리 + family 물려받기          ✅
rotate() 가 새 원문 반환                 ✅
컨트롤러 쿠키 재설정 (공용 메서드)        ✅
UuidTypeHandler + WARNING               ✅ (검증 중 발견한 버그)
@Transactional                          ✅ NOW() 일치 + 롤백 실험
Swagger 설명                             ✅
```

다음은 **3-3-C** — 새 Access Token + 반환 타입 `ApiResponse<TokenResponse>` + "만료 → 401 → 갱신 → 재시도" 전체 시나리오 회귀. → **완료. 아래 참조.**

### 완료 — Refresh Token 3-3-C (새 Access Token + 전체 시나리오 회귀, 2026-09-21)

```text
C-1  rotate() 반환형 확장 — userId 를 밖으로 내보낸다        ✅ 완료
C-2  새 Access Token 발급 + 응답 타입 교체                    ✅ 완료 (이중 회전 버그 발견·수정)
C-3  전체 시나리오 회귀 (만료 → 401 → 갱신 → 재시도)          ✅ 완료
```

3-1·3-2·3-3-A·B 와 같은 기준으로 셋으로 쪼갰다 — 실패했을 때 원인이 **userId 가 안 넘어왔다 / Access 가 안 만들어졌다 / 봉투가 안 바뀌었다** 로 갈라지지 않게 한다. C-1 직후는 겉보기 동작이 3-3-B 와 완전히 같고, 그것이 C-1 의 통과 기준이다.

#### 결정 — 새 Access Token 은 `UserService.reissue()` 가 조합한다

```text
A안  RefreshTokenService.rotate() 안에서 jwtTokenProvider 까지 부른다
B안  컨트롤러가 rotate() 결과로 Access 를 만든다
C안  rotate() 는 (새 원문 + userId) 만 반환하고 UserService.reissue() 가 둘을 조합한다   ← 채택
```

A안은 `RefreshTokenService` 가 다른 토큰 종류의 발급까지 알게 된다. 이 클래스의 책임은 refresh 하나의 생애주기다.

B안은 3-3-A 에서 이미 기각한 형태다. 그때 컨트롤러가 `findLiving` → `markUsed` 절차를 아는 구조를 "보안 세부를 컨트롤러가 아는 것은 계층상 맞지 않다"며 걷어냈는데, **"갱신 = 회전 + Access 재발급"이라는 절차를 컨트롤러가 아는 것**은 같은 종류의 누수다.

C안이면 `UserService.login()` 이 이미 `createAccessToken` + `refreshTokenService.issue()` 를 조합하는 자리이므로 **토큰 쌍을 만드는 지점이 한 곳으로 모인다.** 컨트롤러의 `login` 과 `refresh` 가 같은 모양이 된다.

`reissue()` 에는 `@Transactional` 을 붙이지 않는다. DB 를 건드리는 것은 `rotate()` 안이 전부이고 경계는 3-3-B 에서 이미 거기에 걸었다. 바깥에 한 겹 더 두르면 3-3-B 의 `NOW()` 일치 검증이 무엇을 증명한 것인지 흐려진다.

**재발급 시 사용자 존재를 다시 확인하지 않는다.** 삭제된 사용자에게 새 Access 가 나가도, 그 토큰으로 보호 API 를 치면 `JwtAuthenticationFilter` 가 `findAuthUser` 로 DB 를 조회해 `null` 이면 401 이다. 판정 지점이 이미 하나 있으므로 두 벌로 만들지 않는다.

#### 결정 — `RotateResult` record 를 만든다 (3-3-A·B 기준의 귀결)

3-3-A 에서 `void`, 3-3-B 에서 `String` 이었던 이유는 매번 같았다 — "반환할 값이 없는데 타입부터 만들지 않는다". C-1 에서 처음으로 돌려줄 값이 둘이 된다.

**새로 INSERT 한 `RefreshToken` 행을 그대로 반환하면 되지 않는가?** 안 된다. 그 행에는 **원문이 없다** — 해시만 저장하기 때문이다(2단계 결정). 원문은 메모리에만 잠깐 존재하고 쿠키로 나가면 끝이다. 이 비대칭이 별도 타입이 필요한 진짜 이유다.

#### 결정 — `LoginResponse` / `LoginResult` 를 `TokenResponse` / `TokenResult` 로 rename

두 엔드포인트가 같은 것을 내려보내므로 이름이 그 사실을 말하게 한다. `LoginResponse` 가 담는 것은 "로그인 결과"가 아니라 Access Token 하나다.

필드가 같은 `RefreshResponse` 를 따로 만드는 안은 택하지 않았다 — 나중에 한쪽만 고치는 사고를 부른다. Response 와 Result 를 **함께** 바꿨다. 한쪽만 바꾸면 "Response 는 Token 인데 Result 는 Login" 이 되어 더 어색해진다.

#### 밟은 것 — 한 요청에 회전이 두 번 일어났다 (C-2)

C-1 에서 `.rawToken()` 만 붙여 살려둔 줄을 지우지 않고 `reissue()` 를 그 아래에 덧붙였다.

```java
String rawToken = refreshTokenService.rotate(refreshToken).rawToken();   // 회전 1회차
addRefreshTokenCookie(httpServletResponse, rawToken);
TokenResult tokenResult = userService.reissue(refreshToken);             // 회전 2회차
```

`refreshToken` 은 쿠키로 들어온 원문 그대로다. 1회차가 그것을 소비하면 2회차는 죽은 토큰으로 `findLiving` 을 다시 부른다.

```text
1회차 rotate(R1)   R1 used 찍힘 → R2 INSERT.  커밋됨
                   addRefreshTokenCookie(R2)   Set-Cookie 가 응답에 붙는다
2회차 rotate(R1)   findLiving(R1) → already used → 401
```

**모든 refresh 요청이 401 이 되는데, 그 직전에 R1 은 이미 죽었다.** 3-3-B 의 조용한 로그아웃과 증상이 같지만 원인이 다르다 — 그때는 트랜잭션 경계가 없어서였고, 이번엔 **경계는 멀쩡한데 경계를 두 번 통과**했다. `@Transactional` 은 1회차를 롤백해주지 않는다. 1회차는 정상 종료했으므로 되돌릴 이유가 없다.

응답도 모순된다. `addRefreshTokenCookie` 가 예외보다 먼저 실행되므로 클라이언트는 **401 응답에 유효한 새 쿠키가 실려 오는** 상태를 받는다.

- **컴파일도 통과하고 두 메서드 이름 다 그럴듯하다.** 기능을 "추가"하는 작업이라 기존 줄을 "대체"하는 것으로 보이지 않았다
- 실제 요청 한 번이면 즉시 드러난다. 단계를 쪼개고 매번 회귀를 돌리는 이유
- 수정 후 **`AuthController` 의 `RefreshTokenService` 의존성이 아무도 쓰지 않게 되어 함께 제거했다.** 이것이 단순한 정리가 아니다 — 3-2 에서 `RefreshTokenProvider` 주입을 걷어내고 3-3-A 에서 B안을 기각한 결정이 **실제로 안착했다는 증거가 이 의존성이 사라지는 것**이다. 남겨두면 다음에 또 컨트롤러에서 `rotate()` 를 부르는 길이 열려 있고, 방금 그 길로 한 번 갔다

#### 밟은 것 — `issue()` 를 생성자 인자 안에 넣었다 (C-1 리뷰에서 수정)

```java
return new RotateResult(issue(row.getUserId(), row.getFamilyId()), row.getUserId());
```

`issue()` 는 `INSERT` 하는 호출이다. 부작용이 있는 호출은 **호출 횟수와 순서가 곧 동작**인데, 인자 위치에 들어가면 "객체 하나 만든다"로 읽힌다.

3-3-B 에서 롤백 실험을 되돌릴 때 `issue()` 가 두 번 남을 뻔했던 것을 잡아낸 것은 그 호출이 **줄 맨 앞에 있어서**였다. 인자 안으로 들어가면 같은 사고가 다음엔 안 보인다 — 에러도 안 나고 200 이 나가므로 행을 세기 전에는 드러나지 않는다. 지역변수로 분리했고, 회귀에 **"갱신 1회 = 새 행 1개"** 를 명시적인 확인 항목으로 넣었다.

변수명도 `refreshToken` → `row` 로 바꿨다. 컨트롤러의 `refreshToken`(쿠키 원문)과 같은 이름이라, 4단계에서 행과 원문을 한 메서드에서 같이 다룰 때 충돌한다.

#### 검증 기록 — C-1 (curl, `claudetest01` user 27, 2026-09-21 14:30)

```text
login → refresh 2회        200 / 200 / 200   쿠키 매번 변경
옛 쿠키 재사용              401 INVALID_REFRESH_TOKEN
그 직후 현재 쿠키           200              옛 쿠키 거절이 현재 쿠키를 죽이지 않는다
쿠키 없이                   401
```

```text
 id | family_id   | created_at   | used_at
 46 | 246ac99a…   | 57.736523    | 57.809653
 47 | 246ac99a…   | 57.809653    | 57.890018
 48 | 246ac99a…   | 57.890018    | (NULL)
```

행이 정확히 3개(login 1 + refresh 2) — **갱신 1회당 INSERT 1행.** 고아 행 없음. `used_at = 다음 행 created_at` 이 두 쌍 모두 일치해 `@Transactional` 유지도 확인했다.

#### 밟은 것 — 같은 초에 발급된 Access Token 은 문자열까지 같다 (C-2 검증 중)

C-2 검증에서 login / refresh 1 / refresh 2 의 `accessToken` 이 **완전히 동일한 문자열**이었다. 옛 토큰을 그대로 돌려주는 것처럼 보였다.

```text
login      iat 1789970217  exp 1789972017
refresh 1  iat 1789970217  exp 1789972017     ← 세 요청이 전부 14:56:57 안에서 끝났다
refresh 2  iat 1789970217  exp 1789972017
```

**JWT 의 시각 클레임은 초 단위다.** `sub` 가 같고 `iat`/`exp` 가 같으면 페이로드가 같고, 서명은 결정적이므로 결과 문자열이 바이트까지 같아진다. 14초 뒤 다시 호출하니 `iat 1789970231` 로 달랐다 — `createAccessToken` 이 매번 `Instant.now()` 를 읽으므로 정상이다.

- **"갱신됐다"를 토큰 문자열 비교로 판정하면 안 된다.** 정상 동작을 실패로 읽고 없는 버그를 쫓게 된다. 판정은 **행동**으로 한다 — 만료된 토큰으로 401, 갱신 후 토큰으로 200
- 3-3-A 의 "응답 body 만으로는 판정하지 않았다"와 같은 기준인데, 이번엔 **body 가 오히려 거짓말처럼 보이는** 방향이었다
- 같은 사용자가 같은 초에 두 번 로그인해도 Access Token 이 동일하다. Access 는 상태가 없어 문제되지 않는다

#### 밟은 것 — PowerShell 이 refresh 쿠키를 조용히 버린다 (C-3 준비 중)

`Invoke-RestMethod -SessionVariable` 로 로그인했는데 `$S.Cookies.Count` 가 **0** 이었다. 서버는 쿠키를 정확히 내려보내고 있었다.

```text
Set-Cookie: refreshToken=…; Path=/api/auth/refresh; Max-Age=1209600; …; HttpOnly; SameSite=Lax
```

원인은 .NET Framework `CookieContainer` 의 규칙이다. **`Set-Cookie` 의 `Path` 가 요청 URI 경로의 접두사가 아니면 거부한다.**

```text
요청 경로    /api/auth/login
쿠키 Path    /api/auth/refresh     ← login 의 접두사가 아니다 → 거부
```

옛 규칙(RFC 2109)이고 **브라우저는 이 검사를 하지 않는다** — RFC 6265 가 이 제약을 명시적으로 없앴다. 그래서 브라우저·Swagger·curl 에서는 3-1 부터 멀쩡히 동작했고 PowerShell 에서만 사라졌다. `Invoke-RestMethod` 는 이 거부를 **조용히 삼켜** 변수만 `null` 이 된다.

- **2단계에서 쿠키 `Path` 를 좁힌 설계가 틀린 것이 아니라, 클라이언트마다 쿠키 규칙 해석이 다르다는 것이 드러났다.** "브라우저에서 되니까 된다"는 HTTP 클라이언트 전반에 대해 참이 아니다 — Part B 에서 axios 로 붙일 때 같은 종류를 또 만난다
- 우회: 로그인 응답의 `Set-Cookie` 를 직접 파싱해 `WebRequestSession` 에 `Cookie` 객체로 심는다. **한 번 심고 나면 이후 회전은 자동으로 갱신된다** — refresh 요청의 경로는 `/api/auth/refresh` 라서 위 규칙에 걸리지 않는다
- Swagger UI 로 C-3 를 끝까지 할 수 없는 별개의 이유도 있었다. `OpenApiConfig` 에 `SecurityScheme` 이 없어 **Authorize 버튼이 없고**, 보호 API 를 토큰으로 호출할 방법이 UI 에 없었다 → **해소했다. 아래 참조**

#### 밟은 것 — 검증을 여러 호출로 나눴다가 `$A1` 이 통째로 비었다

첫 C-3 시도에서 `[4] refresh` 가 401 이었다. 앱이 아니라 실행 방식 문제였다 — 쉘 세션이 호출 간에 유지되지 않아 `$A1` / `$S` 가 `null` 이 됐고, 그래서 `[3]` 의 401 은 "만료된 토큰이 거절된 것"이 아니라 **"토큰을 아예 안 보낸 것"** 이었다.

특정한 단서는 `A1 -eq A2 → True` 한 줄이다. 서로 다른 시점의 두 토큰이 같을 리 없으니 둘 다 null 이라는 뜻이다(바로 위 "같은 초" 성질 때문에 이 추론에 단서가 하나 더 필요했다). 성공 회차에서는 같은 줄이 `False` 다.

**3-4 회귀 때 `$T` 가 비어 `(token: false)` 가 나왔던 것과 정확히 같은 함정이다.** 그때 회귀 표에 "헤더 없음" 줄을 넣어둔 이유가 이것이고, 이번엔 그 줄 없이 돌려서 한 번 속았다.

#### 검증 기록 — C-3 전체 시나리오 (PowerShell, `c3test01` user 29, 2026-09-21 15:08~15:10)

`jwt.access-token-expiration` 을 임시로 `1m` 로 낮추고 재기동했다. **한 세션 안에서 연속으로** 수행했다.

```text
[1] login         200  R1=syVwAknK  {"sub":"29","iat":…933,"exp":…993}   ← 수명 60초
[2] projects A1   200
      ─ 70초 대기 ─
[3] projects A1   401   ★ 만료
[4] refresh       200  R2=TjwWv-go  {"sub":"29","iat":…1003,"exp":…1063}
      A1 -eq A2 ?  False           새 토큰, exp 가 갱신 시점 기준으로 재계산
[5] projects A2   200   ★ 재시도 성공
[6] refresh R1    401   already used
[7] refresh none  401   cookie missing
```

```text
 id | family_id   | created_at   | used_at
 63 | 5a6b6e37…   | 15:08:53     | 15:10:03.143186
 64 | 5a6b6e37…   | 15:10:03.143186 | (NULL)
```

- **`[2] 200 → [3] 401 → [4] 200 → [5] 200` 이 끊김 없이 한 흐름에서 나왔다.** 2026-08-21 에 Refresh Token 을 Access Token 바로 뒤가 아니라 **검증 필터 뒤로 미룬 결정이 여기서 회수된다** — 필터가 없었다면 `[3]` 이 200 이라 나머지 세 줄이 아무것도 증명하지 못했다
- 갱신 1회 = 새 행 1개, family 동일, `used_at = created_at` (`@Transactional` 유지)
- 검증 후 `access-token-expiration` 을 `30m` 으로 복구하고 `git diff` 가 비어 있는 것을 확인했다

#### 정리 — Swagger 설명 (3-3-C)

`summary` 를 3-3-C 로 바꾸고 새 Access Token 이 `data.accessToken` 으로 내려가는 것, 로그인 응답과 같은 `TokenResponse` 인 것을 적었다. "data 는 null" 문단을 걷어냈다.

이번 단계에서 밟은 두 가지도 설명에 넣었다 — **같은 초에 발급하면 토큰 문자열이 같아진다**(정상), **브라우저가 아닌 클라이언트는 `Path` 불일치로 쿠키를 버릴 수 있다**(서버가 아니라 클라이언트를 먼저 의심한다). 범위로는 재사용 탐지 부재(4단계)와 로그아웃 부재(5단계)를 남겼다.

#### 정리 — Swagger Authorize 버튼 (2026-09-21)

C-3 를 PowerShell 로 돌려야 했던 이유 중 하나를 없앴다. 기능이 아니라 **이미 도입한 Swagger 의 확장**이다.

```text
components.securitySchemes.bearerAuth   어떤 인증 수단이 있는가   → Authorize 버튼이 생긴다
security: [{ bearerAuth: [] }]          어떤 요청에 적용하는가    → 요청에 헤더가 실린다
```

**둘 다 필요하다.** 앞의 것만 넣으면 버튼은 생기지만 값을 넣어도 요청에 실리지 않는다.

적용 범위는 **전역(`addSecurityItem`)** 으로 했다. 컨트롤러마다 `@SecurityRequirement` 를 붙이는 쪽이 문서로서는 정확하지만, 컨트롤러가 늘 때마다 붙여야 하고 빠뜨리면 조용히 안 된다. 지금 목적은 테스트 편의다.

그 대가로 `signup` / `login` / `refresh` 에도 자물쇠가 붙고 Authorization 헤더가 실린다. **동작에는 영향이 없다** — 셋 다 `permitAll` 이고, 만료된 토큰이 실려도 `JwtAuthenticationFilter` 가 예외를 삼켜 `SecurityContext` 만 빈 채로 통과한다. 3단계에서 "예외를 삼킨다"고 정해둔 동작이 여기서 값을 한다. 문서 정확도가 필요해지면 그 셋에 `@SecurityRequirement(name = "")` 로 전역 설정을 무효화하면 된다.

`scheme("bearer")` 이므로 **Swagger UI 가 `Bearer ` 접두사를 붙인다.** Authorize 창에는 토큰 값만 넣는다 — `Bearer eyJ…` 를 통째로 넣으면 `Bearer Bearer eyJ…` 가 되어 401 이다. `Info` 설명에 그 안내를 넣었다.

검증: 재기동 후 Authorize 버튼 표시 → 로그인 토큰으로 Authorize → 보호 API 200 → Logout 후 같은 요청 401. **마지막 줄이 "헤더가 실려서 200 인지, 원래 열려 있어서 200 인지"를 가른다** (3-4 회귀 표의 "헤더 없음" 줄과 같은 역할).

#### 3-3-C 완료 (2026-09-21)

```text
RotateResult + rotate() 반환형 확장        ✅
UserService.reissue()                       ✅ login 과 대칭, @Transactional 없음
TokenResponse / TokenResult rename          ✅
AuthController 의 RefreshTokenService 제거   ✅ 계층 결정이 코드로 확인됨
전체 시나리오 회귀                           ✅ 만료 → 401 → 갱신 → 재시도
Swagger 설명                                 ✅
```

**3단계(회전)가 끝났다.** `Refresh Token (HttpOnly Cookie) + 로그아웃` 항목 자체는 아직 완료가 아니다 — 4단계(재사용 탐지)와 5단계(로그아웃)가 남아 있다.

다음은 **4단계 — 재사용 탐지.** 검증 기준은 3-3-B 기록에 이미 남겨둔 그 줄이다: 옛 쿠키를 재사용한 뒤 **현재 쿠키가 200 이던 것이 401 로 바뀌어야 한다.** 지금은 재사용을 거절만 하고 family 를 죽이지 않는다. → **완료. 아래 참조.**

### 완료 — Refresh Token 4단계 (재사용 탐지, 2026-09-21)

```text
4-A-1  revokeFamily 를 RefreshTokenService 안에 두고 자기 호출로 배선   ✅ 대조군 확보 (의도적으로 동작하지 않는 상태)
4-A-2  RefreshTokenRevocationService 로 분리 → REQUIRES_NEW 실동작      ✅ 완료
4-B    갈래별 회귀 (race / revoked / not found / expired)               ✅ 완료
```

**완료 조건은 3-3-B 기록에 이미 찍혀 있던 줄이다** — 옛 쿠키를 재사용한 뒤 현재 쿠키의 refresh 가 **200 에서 401 로** 바뀌는 것. 설계에서 회전과 탐지를 세트로 묶은 이유("회전만 하고 탐지를 안 하면 탈취자가 먼저 갱신했을 때 서버가 그 사건을 본 적이 없다")가 여기서 닫힌다.

#### 결정 — `revoked` 갈래에서는 무효화하지 않는다

**회전 구조상 한 family 에는 살아 있는 토큰이 최대 하나다.** `rotate()` 가 옛 행을 `used` 로 찍고 새 행 하나를 넣는 것을 한 트랜잭션에서 하고, `markUsed` 의 조건부 `WHERE` 가 동시 회전 중 하나만 통과시키기 때문이다.

따라서 어떤 행이 `revoked` 라는 것은 **그 family 에 죽일 것이 이미 남아 있지 않다**는 뜻이다. 호출해도 `0 rows` 이므로 "안 해도 된다"가 아니라 **할 일이 없다.** (회귀 `[5]` 에서 `revoked_at` 이 마이크로초까지 그대로인 것으로 확인했다.)

이 불변식은 5단계에서 "토큰 하나만 죽일까 family 를 죽일까"를 판단할 때 다시 쓴다.

#### 결정 — 무효화 대상은 **아직 쓸 수 있는 행만**

```text
A  WHERE family_id = ? AND revoked_at IS NULL                        family 전체
B  WHERE family_id = ? AND revoked_at IS NULL AND used_at IS NULL    살아 있는 행만   ← 채택
```

기능상 차이는 없다. 실제로 쓸 수 있는 행은 두 컬럼이 모두 NULL 인 것뿐이라, 소진된 행에 `revoked_at` 을 더 찍어도 막히는 것이 없다.

차이는 **의미**이고, 그 의미는 V4 마이그레이션 주석이 이미 선언하고 있다.

```sql
-- used_at    정상 회전으로 소진됨
-- revoked_at 재사용 탐지 / 로그아웃으로 무효화됨
```

A안이면 한 행에 둘 다 찍혀 "정상 소진됐는데 무효화도 됐다"가 되고, 사후 조사에서 어느 행이 실제로 죽임당한 것인지 구분이 사라진다. B안이면 **`revoked_at` 이 찍힌 행 = 탈취 시점에 살아 있던 토큰**이 되어 기록 자체가 정보를 갖는다. 회귀 `[5]` 의 `83:- 84:17:27:05` 가 그 모습이다.

#### 결정 — 무효화는 회전과 **별개 트랜잭션**에서 커밋한다

이 단계에서 처음으로 **실패 경로가 쓰기를 한다.** 그런데 그 쓰기가 예외와 함께 사라진다.

```text
InvalidRefreshTokenException extends RuntimeException
rotate() 의 @Transactional 은 RuntimeException 에서 기본 롤백
→ revokeFamily 의 UPDATE 도 함께 되돌아간다
```

```text
A  Propagation.REQUIRES_NEW 로 별도 트랜잭션                ← 채택
B  탐지/무효화를 rotate() 트랜잭션 밖으로 (예외를 잡는 바깥 계층)
C  noRollbackFor 로 이 예외에서는 롤백하지 않게 한다
```

C 는 **경계 전체의 롤백 규칙을 바꾼다.** `not found` / `expired` 등 같은 예외가 나는 다른 경로에서도 롤백이 꺼지며, "지금은 그 경로에 쓰기가 없다"에 기대는 설정이다. B 는 `GlobalExceptionHandler` 가 비즈니스 쓰기를 하게 되는 모양이 될 수 있다.

A 를 택한 근거는 사실 그 자체다 — **무효화는 회전의 성패와 무관하게 남아야 하는 별개의 사건**이고, 그것을 코드에서 가장 직접적으로 말하는 것이 별도 트랜잭션이다.

#### 결정 — 탐지 호출은 `findLiving` 의 갈래 안에 둔다

대안은 `rotate()` 가 예외를 잡아 사유를 보고 판단하는 것인데, **사유가 문자열(`"already used"`)이라 로그용 문구에 동작을 걸게 된다.** 나중에 문구를 다듬는 순간 탐지가 조용히 멈춘다.

대가는 "조회" 메서드가 쓰기를 한다는 점이다. 지금은 `findLiving` 을 `rotate()` 만 부르므로 문제가 없지만, **5단계에서 로그아웃이 `findLiving` 을 부를 때 탐지도 함께 도는 것이 맞는지** 그때 판단해야 한다. 미리 대비하지 않고 사실만 남긴다.

#### 밟은 것 (의도적으로) — 자기 호출이면 `REQUIRES_NEW` 가 조용히 무시된다

3-3-A 에서 `@Transactional` 을 일부러 나중에 붙인 것과 같은 이유로, **먼저 동작하지 않는 상태를 만들어 보고 갔다.** 대조군이 없으면 "탐지 코드가 아예 없는 것"과 "롤백돼서 사라진 것"의 증상이 완전히 같기 때문이다.

```text
A-1 (RefreshTokenService 안, this.revokeFamily())
  [2] 재사용        401  + 로그 "reuse detected: revoked=1"
  [3] psql          revoked_at 없음
  [4] 현재 쿠키      200      ← family 가 살아 있다
```

**로그는 `revoked=1` 이라고 말한다. 거짓이 아니다** — UPDATE 는 실제로 1행을 갱신했고 MyBatis 가 그 숫자를 정확히 돌려줬다. 그런데 직후의 예외로 `rotate()` 의 트랜잭션이 롤백되며 그 UPDATE 가 함께 사라진다.

원인은 프록시다. `@Transactional` 은 메서드 안에 트랜잭션 코드를 넣는 것이 아니라, Spring 이 빈을 **프록시로 감싸서** 등록하고 **프록시가** 경계를 처리한다.

```text
A-1  target.findLiving() → this.revokeFamily()          프록시를 건너뛴다
     → 애노테이션을 읽는 코드가 실행될 기회가 없다. 에러도 경고도 없다
     → UPDATE 가 rotate() 의 T1 안에서 돌고 T1 과 함께 롤백

A-2  target.findLiving() → 주입된프록시.revokeFamily()   프록시를 통과한다
     → T1 보류, T2 시작 → UPDATE → T2 커밋 (★ 예외보다 먼저 확정)
     → 이후 T1 이 롤백돼도 T2 는 되돌릴 수 없다
```

| | A-1 (자기 호출) | A-2 (별도 빈) |
|---|---|---|
| 호출 | `this.revokeFamily()` | 주입된 프록시 |
| `REQUIRES_NEW` | **무시됨** | 동작 |
| UPDATE 가 도는 트랜잭션 | `rotate()` 의 T1 | 별도 T2 |
| 예외 후 | T1 롤백 → **UPDATE 소멸** | T2 이미 커밋 → **남음** |
| 로그 | `revoked=1` | `revoked=1` |
| DB `revoked_at` | 없음 | **있음** |
| `[4]` | **200** | **401** |

- **같은 코드, 같은 애노테이션, 같은 SQL 이다.** 달라진 것은 *누구를 통해 부르느냐* 하나뿐이다
- **로그 줄이 두 경우 완전히 같다.** 로그만 근거로 삼았다면 A-1 을 완료로 기록했을 것이고, 그 버그는 **실제 탈취가 일어나기 전까지 아무도 모른다**
- **3-3-A 의 "자기 호출 함정은 이 구조에 해당하지 않는다"와 모순이 아니다.** 그때는 `markUsed` 가 바깥 트랜잭션을 *물려받으면 됐고*, 이번엔 *분리돼야* 한다. 자기 호출은 **경계를 새로 만드는 일만** 못 한다
- 같은 클래스에서 자기 프록시를 주입받는 방법도 있지만 순환 참조를 만들고 "왜 자기를 주입받지?"라는 질문을 남긴다. 분리하면 경계가 구조로 보인다

#### 검증 기록 — 4-A-2 핵심 경로 (`a4test01`, 2026-09-21 16:54)

```text
[1] login               200   A
[1] refresh A           200   B        78 used → 79
[2] refresh A 재사용      401          탐지 + family 무효화
[4] refresh B (현재)     401          ★ 3-3-B 이후 계속 200 이던 줄
[6] 재로그인             200   C        새 family
[7] refresh C           200          옛 사고가 새 family 를 막지 않는다
```

```text
 id | family_id   | created_at | used_at    | revoked_at
 81 | 54b5ccab…   | 35.088787  |            |
 80 | 54b5ccab…   | 35.071124  | 35.088787  |
 79 | d682a5bb…   | 34.949232  |            | 34.982706    ★ 살아 있던 행만 죽었다
 78 | d682a5bb…   | 34.838093  | 34.949232  |              정상 소진. revoked 없음
```

`[6] [7]` 을 뺄 수 없는 이유 — **탐지가 계정을 잠그지 않는다**를 보는 줄이고, family 단위 무효화를 택한 근거가 거기 있다.

#### 검증 기록 — race 갈래 재현 (2026-09-21 17:23)

**확인하려는 것은 기능이 있다는 것이 아니라 일부러 없다는 것이다.** 3-3-A 에서 우연히 도달했던 경로를 이번엔 의도적으로 만들었다.

```text
psql    UPDATE refresh_tokens SET used_at = NOW() WHERE id = 82;  + pg_sleep  (커밋 보류)
앱      그 사이에 refresh
```

```text
refresh status=401   소요 6.3초
 id | created_at | used_at      | revoked_at
 82 | 17:23:29   | (수동 UPDATE) | (없음)  ★
```

- **6.3초라는 소요 시간 자체가 race 경로에 도달했다는 증거다.** `findLiving` 에서 걸렸다면 즉시 401 이고 락을 만날 일이 없다
- 원리 셋이 겹친다 — **READ COMMITTED**(미커밋 변경이 안 보여 `findLiving` 통과) → **행 락**(`markUsed` 가 대기) → **WHERE 재평가**(커밋 후 최신 버전으로 다시 보아 0 행)
- `revoked_at` 없음 + 새 행 없음(`rotate()` 통째로 롤백)
- **3-3-A 에서 로그를 `already used` / `already used (race)` 로 나눠둔 결정이 여기서 값을 냈다.** 그때 합쳤다면 지금 **탭 두 개 연 사용자가 로그아웃된다.** "이미 지나간 사건을 되살릴 수는 없다"고 적어둔 그 정보가 4단계의 오탐 방지 그 자체였다
- 주의: `BEGIN` 없이 psql 이 바로 커밋하면 `findLiving` 이 먼저 걸러 **`already used`(race 아님)** 가 되고, 그때는 family 가 죽는다. 보려는 갈래가 아니다
- 실험 후 그 family 는 사실상 로그아웃 상태다(살아 있는 토큰이 없다). 수동 조작의 결과이며 버그가 아니다

#### 검증 기록 — 나머지 갈래 (2026-09-21 17:27)

```text
[5] revoked      401   revoked_at 이 마이크로초까지 그대로 (83:- 84:17:27:05.19722)
[6a] not found   401   전체행/revoked 79/3 → 79/3.  행을 못 찾았으니 family 를 알 수도 없다
[6b] expired     401   expires_at 을 하루 전으로 조작.  revoked_at 없음
```

| 갈래 | 응답 | `revokeFamily` | 근거 |
|---|---|---|---|
| `already used` | 401 | **실행** | 시간차 있는 재사용 = 탈취 의심 |
| `already used (race)` | 401 | 안 함 | 밀리초 경합 = 동시 갱신 의심 |
| `revoked` | 401 | 안 함 | 죽일 것이 이미 없다 |
| `not found` | 401 | 안 함 | family 를 알 수 없다 |
| `expired` | 401 | 안 함 | 정상 만료 |

**응답은 다섯 갈래 모두 `401 / INVALID_REFRESH_TOKEN` 하나다.** 3-1 의 "응답은 합치고 로그에서만 구분한다"가 유지되고, 그 위에서 **부작용만 갈래별로 다르다.** 밖에서는 구분되지 않는데 안에서는 정확히 하나만 다르게 동작한다.

`expired` 를 무효화하지 않는 이유는 **오래 안 들어온 사용자를 탈취로 취급하게 되기 때문**이다.

#### 관찰 — `TIMESTAMP` 컬럼의 시각이 쓰는 쪽 타임존을 따른다 (범위 밖)

race 재현 중 드러났다.

```text
82  created_at  17:23:29.181467   ← 앱(JVM, Asia/Seoul)이 쓴 값
    used_at     08:23:29.994437   ← psql(컨테이너, Etc/UTC)이 쓴 값.  9시간 이르다
```

3-3-A 의 "`NOW()` 는 트랜잭션 시작 시각" 문제가 아니라 **타임존**이다. 시각 컬럼이 전부 `TIMESTAMP`(타임존 없음)라 `NOW()` 가 **쓰는 쪽 세션의 타임존으로 렌더링된 값**으로 저장된다.

**현재 동작에는 영향이 없다.** 앱의 모든 비교(`expires_at <= NOW()`, `NOW() + interval`)가 같은 커넥션 타임존 안에서 일어나 일관된다. 어긋나는 것은 psql 에서 손으로 읽고 쓸 때뿐이다.

다만 잠재적 지뢰다 — 관리 쿼리를 psql 에서 돌리거나 운영 JVM 의 타임존이 다르면 같은 컬럼에 두 기준의 값이 섞인다. V4 에서 "시각은 기존 테이블과 맞춰 `TIMESTAMP` 로 둔다"고 결정한 것의 대가이며, 나중에 `TIMESTAMPTZ` 전환을 검토할 때 근거가 될 실측으로 남긴다. **4단계 범위가 아니므로 고치지 않았다.**

#### 정리 — Swagger 설명 (4단계)

`summary` 를 4단계로 바꾸고 재사용 탐지 문단을 넣었다. **옛 쿠키를 한 번 내밀면 현재 쿠키도 함께 죽는 것이 의도된 동작**이라는 것(탈취자와 정당한 사용자를 구분할 방법이 없으므로 둘 다 끊고 재로그인을 요구한다), 계정이 잠기지는 않는다는 것, 소진과 무효화를 섞어 기록하지 않는다는 것을 적었다. **다섯 실패가 모두 탐지 대상은 아니라는 것**과 동시 갱신 경합을 제외하는 이유도 명시했다. 범위로는 로그아웃 부재(5단계)만 남았다.

#### 4단계 완료 (2026-09-21)

```text
RefreshTokenMapper.revokeFamily + XML           ✅ 살아 있는 행만 (used_at IS NULL AND revoked_at IS NULL)
RefreshTokenRevocationService                    ✅ REQUIRES_NEW, 별도 빈
findLiving 의 already used 갈래에 배선            ✅
갈래별 회귀 5종                                   ✅
Swagger 설명                                      ✅
```

**회전 + 탐지가 세트로 닫혔다.** 남은 것은 5단계(로그아웃)뿐이다.

#### 다음 작업 — 5단계 로그아웃 (2026-09-21 기준, 시작 전)

설계에서 "저장하기로 한 이상 거의 공짜로 따라온다"고 적었지만, 실제로 **먼저 정할 것이 둘 있다.** 구현을 시작할 때 이 둘부터 결론을 낸다.

**1. 토큰 하나만 죽일 것인가, family 를 죽일 것인가**

4단계에서 확인한 불변식이 이 판단을 바꾼다 — **한 family 에 살아 있는 토큰은 최대 하나다.** 그렇다면 둘의 결과가 같아지는 경우와 갈라지는 경우가 어디인지, `revokeFamily` 를 그대로 재사용할 수 있는지(그러면 메서드 이름이 "재사용 탐지"만 뜻하지 않게 된다)를 함께 본다.

**2. CSRF — 쿠키를 택한 대가를 여기서 정리한다**

설계에 이미 적어둔 문장이 그대로 숙제다.

> refresh 자체는 피해가 제한적이다(새 Access 는 body 로 나가고 CORS 가 다른 Origin 의 응답 읽기를 막는다. 공격자가 할 수 있는 건 강제 회전 정도).
> **로그아웃은 다르다. CSRF 로 호출되면 강제 로그아웃이라는 실제 피해가 있다.** `SameSite` + `Path` 로 어디까지 막히고 무엇이 남는지 구현 시점에 정리한다.

**3. (4단계에서 넘어온 것) `findLiving` 을 로그아웃이 부를 때 탐지도 함께 돌 것인가**

지금 `findLiving` 의 `already used` 갈래는 `revokeFamily` 를 부른다. 로그아웃이 같은 메서드를 재사용하면 **이미 사용된 토큰으로 로그아웃을 시도한 것만으로 재사용 탐지가 발동한다.** 그게 맞는 해석인지 그때 판단한다 — 4단계 기록의 "미리 대비하지 않고 사실만 남긴다"가 가리키는 지점이다.

#### 결정 — 로그아웃 경로와 쿠키 `Path` (2026-09-22, 사용자 결정)

위 셋보다 먼저 걸린 것이 있다. **쿠키가 `Path=/api/auth/refresh` 라서 `/api/auth/logout` 에는 붙지 않는다.** 브라우저는 요청 경로가 `Path` 로 시작할 때만 쿠키를 싣는다.

- 쿠키 삭제 자체는 된다 — `Set-Cookie` 의 `Path` 는 요청 경로와 무관하므로 어느 응답에서든 `Path=/api/auth/refresh; Max-Age=0` 을 내릴 수 있다
- **DB 무효화가 안 된다.** 서버가 받는 쿠키가 없으니 어느 family 를 죽일지 모른다. 브라우저에서만 지워지고 행은 살아 있어, 탈취된 사본은 계속 쓸 수 있다. "Stateful 로 저장해야 로그아웃이 가능하다"는 설계 근거가 무너진다

검토한 선택지:

```
A  POST /api/auth/logout + Path 를 /api/auth 로 넓힘      ← 채택
B  DELETE /api/auth/refresh (Path 유지)
C  /api/auth/logout + Access Token 의 userId 로 무효화
   → "이 기기"가 아니라 "모든 기기" 로그아웃이 되고, Access 만료 시 로그아웃 불가. 범위가 바뀐다
(  /api/auth/refresh/logout 은 동작은 하지만 B 가 같은 장점(Path 유지)에 preflight 까지 가져 우위.
   쿠키 Path 라는 구현 제약이 URL 설계로 새어 나온 모양이라 선택지에서 뺐다 )
```

**A 를 택한 이유**

- **URL 은 구현 제약이 아니라 의도를 드러낸다.** 로그아웃은 login·refresh 와 나란한 인증 동작이다. B 는 `Path` 를 지키려고 URL 을 맞춘 모양이다
- **넓혀서 잃는 것이 작다.** `Path` 를 좁힌 핵심 이득 — 일반 API(`/api/projects` 등)에 refresh 쿠키가 실리지 않는 것 — 은 `/api/auth` 에서도 유지된다. 추가로 받는 곳은 `/login`, `/signup` 뿐이고 둘 다 쿠키를 읽지 않는다
- **CSRF 차이가 결정적이지 않다.** B 의 `DELETE` → preflight 이점은 실재한다. 그러나 로그아웃 CSRF 의 피해 상한은 강제 로그아웃이고, 크로스사이트 POST 는 `SameSite=Lax` 가 이미 쿠키를 싣지 않는다. 남는 것은 같은 사이트의 다른 Origin(서브도메인)이며 현재 해당 없다 — 숙제 2번은 이 잔여 위험을 기록하는 것으로 닫는다
- **1521줄에서 예고한 추출이 강제된다.** 발급 쿠키와 삭제 쿠키의 `Path` 가 한 글자라도 다르면 삭제가 먹지 않으므로 쿠키 생성을 한 곳에 모아야 한다

**대가 / 확인할 것**

- **브라우저의 옛 쿠키(`Path=/api/auth/refresh`)는 새 삭제 쿠키로 지워지지 않는다.** 쿠키는 이름 + `Path` 로 구분되어 공존한다. 개발 중에는 직접 지운다
- **`Path` 변경 후 refresh 회귀.** `/api/auth/refresh` 에 쿠키가 여전히 붙는지(`/api/auth` 의 하위 경로이므로 붙어야 한다) 실제 요청으로 확인한다
- 1·3번(토큰 하나 vs family, `findLiving` 재사용 시 탐지)은 여전히 구현 시작 시 결론 낸다 → 1번은 아래에서 결정했다

#### 결정 — 1번: family 단위 무효화, 0행이어도 200 (2026-09-22, 사용자 결정)

**출발점 — 정상 경로에서는 둘이 같은 행을 건드린다.** `revokeFamily` SQL 은 family 전체가 아니라 살아 있는 행만 본다.

```sql
WHERE family_id = #{familyId}
    AND used_at IS NULL AND revoked_at IS NULL
```

불변식(한 family 에 살아 있는 토큰은 최대 하나)과 겹치면 id 기준이든 family 기준이든 **같은 한 행**을 UPDATE 한다. 따라서 판단 기준은 "내민 토큰이 살아 있는 그 토큰이 아닐 때"다.

**갈라지는 경우**

```
① 로그아웃 ∥ refresh 동시 (탭 두 개 / 401 후 자동 갱신 중)
   T1 logout   findLiving(R1) 통과
   T2 refresh  rotate(R1) → R1 used, R2 발급, 커밋
   T1 logout   무효화
     id 기준      R1 은 이미 used → 0 행. 로그아웃이 조용히 실패하고 R2 로 세션이 산다
     family 기준  R2 를 죽인다. 로그아웃 성공

② 불변식이 깨졌을 때
     id 기준은 살아 있는 두 번째 행을 놓친다. family 기준은 버그가 있어도 정확하다
```

②의 "깨지는 버그"는 구체적으로 이런 것이다. **이 불변식은 스키마가 아니라 코드 세 군데가 함께 지킨다** — 하나가 무너지면 DB 는 조용히 받아들인다.

- `markUsed` 의 `AND used_at IS NULL` 제거 / 행 수 미확인 → 동시 rotate 둘 다 통과해 R2·R3 가 함께 산다 (4단계 race 실험이 막힌 바로 그 한 줄)
- `rotate()` 의 `@Transactional` 제거 + `issue` → `markUsed` 순서 → INSERT 만 커밋되면 R1·R2 가 함께 산다 (3-3-B 조용한 로그아웃의 반대 모양)
- `issue()` 에 기존 `familyId` 가 잘못 넘어감 → 서로 다른 로그인이 한 family 에 섞인다
- 수동 DB 조작

※ 3-3-C 이중 회전 버그는 여기 해당하지 않는다. 2회차가 `already used` 로 떨어져 살아 있는 행은 R2 하나였다 — 그 버그는 "401 에 유효한 새 쿠키가 실린" 응답 모순이었다.

DB 가 직접 강제하려면 부분 유니크 인덱스(`UNIQUE (family_id) WHERE used_at IS NULL AND revoked_at IS NULL`)가 있다. 5단계 범위 밖이며 도입하지 않는다. family 기준 무효화는 **로그아웃의 정확성을 코드가 지키는 불변식에 걸지 않는** 선택이다.

**family 를 택한 이유** — ①② 모두에서 family 가 옳다. 개념적으로도 family 의 정의가 **"로그인 1회"** 이고, 로그아웃은 그 로그인을 끝내는 것이다. 개별 토큰은 회전이 거쳐 간 중간 상태일 뿐이다.

**재사용 범위 — SQL 은 재사용, 서비스 메서드는 재사용하지 않는다**

- `RefreshTokenMapper.revokeFamily` 는 그대로 쓴다. 이름이 "왜"가 아니라 "무엇을"을 말하므로 로그아웃이 불러도 거짓말이 되지 않는다
- `RefreshTokenRevocationService.revokeFamily` 는 쓰지 않는다
    - `log.warn("refresh token reuse detected ...")` — 정상 로그아웃마다 탈취 경보가 찍힌다
    - 이 서비스가 분리된 이유는 `REQUIRES_NEW` (예외를 던져도 무효화는 커밋돼야 함)다. 로그아웃은 예외로 끝나는 흐름이 아니라 그 경계가 필요 없다
    - 즉 이름은 중립이지만 **의미는 "재사용 탐지 대응"** 이다

**UPDATE 가 0 행이면(이미 죽은 family) 200 — 로그아웃은 멱등하다**

- **목표는 행위가 아니라 끝 상태다.** "이 세션이 살아 있지 않다"는 상태는 이미 달성됐다. 0 행이 되는 경로(버튼 두 번, 탐지로 이미 죽음, 네트워크 재시도)도 모두 정상 경로다
- **쿠키 삭제는 DB 결과와 무관하게 항상 한다.** 401 로 거절하는 흐름은 삭제 쿠키를 빠뜨리기 쉽고, 죽은 쿠키가 남아 다음 refresh 마다 401 을 만든다
- **프론트 루프 방지 (Part B).** "401 → refresh → 재요청" 인터셉터가 로그아웃의 401 을 받으면 로그아웃 → 갱신 → 실패 → 로그아웃 경로가 생긴다. 로그아웃이 항상 성공하면 경로 자체가 없다
- **호출자가 401 로 할 수 있는 게 없다.** 응답 코드는 호출자의 다음 행동을 바꿀 때 의미가 있다

대가는 실패가 응답에서 보이지 않는다는 것이다. **0 행은 로그로 구분해 `info`/`debug` 로 남긴다.** `warn` 은 아니다 — 정상 경로이기 때문이다. 3-3-A 에서 `already used` / `already used (race)` 를 나눈 것과 같은 기준: 응답은 하나로, 사후 조사 정보는 로그에.

**3번에 미치는 영향 — `findLiving` 을 그대로 쓸 수 없다**

`findLiving` 은 쿠키 없음 / 해시 불일치 / used / revoked / 만료에서 모두 던지고, 그대로 401 이 된다. "항상 200" 과 충돌하므로 로그아웃에는 **던지지 않는 조회**(해시로 행을 찾아 `family_id` 만 얻는 것)가 필요하다.

그러면 3번의 모양이 바뀐다. 옛 토큰으로 로그아웃해도 **어차피 family 를 죽이므로 DB 결과는 탐지 여부와 무관하게 같다.** 남는 질문은 하나다 — **"옛 토큰으로 온 로그아웃을 탈취 경보(`warn`)로 기록할 것인가."**

#### 결정 — 2번: CSRF 잔여 위험 수용 + 로그아웃 `permitAll` (2026-09-22, 사용자 결정)

**공격의 모양.** 악성 페이지가 `POST /api/auth/logout` 을 유발한다. 로그아웃은 쿠키만으로 대상을 찾으므로 **쿠키가 실리면 성공한다.** 응답을 읽을 필요가 없어 CORS 는 방어가 아니다 — CORS 는 응답 읽기를 막을 뿐 요청 전송을 막지 않는다. refresh 때의 근거 3번("새 Access 는 body 로 나가 못 읽는다")이 로그아웃에는 성립하지 않는다. 방어는 전적으로 **쿠키가 실리는가**에 달린다.

**`SameSite=Lax` 가 막는 것과 남기는 것** — `SameSite` 는 Origin 이 아니라 **site**(등록 도메인) 기준이다. 포트·서브도메인을 구분하지 않는다.

```
evil.com (크로스사이트)                 Lax → POST 에 쿠키 안 실림     막힘
blog.jiralite.com (같은 사이트 다른 Origin)  실림                        뚫림
localhost:3000 의 다른 앱 (개발 중)         실림 (포트 무시)            뚫림
```

- 같은 사이트 안에서는 폼 POST 로 충분하다. 폼 POST 는 preflight 가 없어 CORS 허용 목록 밖의 Origin 도 **보낼 수는** 있다
- Chrome 의 "Lax 도 발급 후 2분간 크로스사이트 POST 허용" 예외는 SameSite 를 **명시하지 않은** 쿠키에만 적용된다. `.sameSite("Lax")` 로 명시했으므로 해당 없다

**남는 위험: 같은 사이트의 다른 Origin 을 공격자가 장악한 경우. 피해 상한은 강제 로그아웃.**

검토한 선택지:

```
a  잔여 위험 수용 + 근거 기록                                    ← 채택
b  로그아웃에서 Origin 헤더 확인 (허용 목록이 CORS 빈과 두 벌이 되지 않게 해야 함)
c  커스텀 헤더 요구 → 폼으로 못 보내고 preflight 가 걸려 CORS 가 막음 (프론트가 헤더를 붙여야 함)
d  로그아웃에 Access Token 요구 → CSRF 원천 차단이나, 만료 시 로그아웃 불가. 1번 "항상 200" 과 충돌
e  Spring Security CSRF 토큰 → 위협 크기에 비해 과함
```

**a 를 택한 이유**

- 같은 사이트의 다른 Origin 을 장악했다면 이미 쿠키 덮어쓰기(cookie tossing) 같은 더 큰 공격이 가능하다. 그 상황에서 강제 로그아웃은 가장 작은 피해다
- 크로스사이트는 `SameSite=Lax` 가 이미 막는다
- b·c 는 "같은 사이트를 신뢰할 수 없는 환경"이 실제로 생겼을 때 도입한다. 이유 없이 선행 도입하지 않는다 (CLAUDE.md §7)

**따라오는 결정 — `POST /api/auth/logout` 은 `permitAll`**

`anyRequest().authenticated()` 에 걸리면 Access Token 이 만료된 사용자가 401 을 받고 로그아웃하지 못한다. 쿠키만으로 대상을 찾는다는 1번 결정과 일관되게 연다. **로그아웃은 인증이 필요 없는 엔드포인트가 된다** — 대상 식별 수단이 Access Token 이 아니라 refresh 쿠키이기 때문이다. 메서드까지 지정한다(`/api/auth/**` 를 통째로 열지 않는다는 Authentication 단계 기준 유지).

**구현 시 함께 고칠 것 — `SecurityConfig` CSRF 주석**

- 근거 1번 "쿠키가 실리는 경로가 `Path=/api/auth/refresh` 하나뿐" → `Path=/api/auth` 로 바뀌므로 틀린 문장이 된다. `/login`·`/signup` 은 쿠키를 읽지 않아 표적이 아니라는 점으로 고친다
- 근거 3번은 refresh 에만 해당함을 명시하고, 로그아웃은 "잔여 위험 수용 (같은 사이트 다른 Origin, 피해 상한 강제 로그아웃)" 으로 추가한다
- "다시 재판단할 시점: 로그아웃(5단계)" 문장은 재판단 완료로 바꾼다. **재판단했다는 사실을 남기는 것이 요지다** (4단계 기록과 같은 기준)

#### 결정 — 3번: 옛 토큰 로그아웃은 탐지가 아니다, `info` + 사유 구분 (2026-09-22, 사용자 결정)

1·2번으로 DB 결과는 이미 정해졌다 — 탐지하든 안 하든 **family 무효화 + 200.** 남은 질문은 **이 사건을 `warn`(탈취 경보)으로 남길 가치가 있는가** 하나다.

판단 기준은 **신호가 탈취를 얼마나 잘 가리키는가**다. `warn` 은 "사람이 들여다봐야 한다"는 뜻이고, 정상 사용자에게서 자주 나오는 신호에 걸면 경보 피로로 진짜 경보가 묻힌다.

**정상 사용자가 옛 토큰으로 로그아웃하는 경로**

```
(1) 갱신 직후 로그아웃이 엇갈림
    탭A refresh → R1 used, R2 발급, 커밋
    탭B logout  → R1 을 싣고 이미 출발한 요청 도착 → R1 은 used

(2) refresh 응답 유실
    서버는 R2 로 회전했지만 Set-Cookie 가 닿지 못함 → 클라이언트는 R1 으로 로그아웃
```

(1)은 1번 결정 ① race 와 순서만 다른 같은 상황이다. 거기서 "family 기준이라 안전하다"고 정리한 정상 상황이 `warn` 을 걸면 탈취 경보로 찍힌다.

**공격자가 옛 토큰으로 로그아웃할 이유는 거의 없다.** 훔친 R1 으로 원하는 것은 새 Access Token 이라 refresh 를 부른다. 로그아웃은 얻는 것 없이 자기가 쥔 family 를 스스로 죽인다.

**같은 "옛 토큰 재사용"이라도 엔드포인트에 따라 신호의 의미가 다르다.**

```
refresh  옛 토큰으로 새 권한을 얻으려는 시도  → 탈취의 증거
logout   옛 토큰으로 세션을 끝내려는 시도      → 대부분 정상 경로
```

검토한 선택지:

```
a  warn (재사용 탐지와 동일)       모든 재사용을 같은 사건으로 봄. 정상 경로에서 오탐
b  info + 사유 구분 (used token)   사실은 남기되 경보로 보지 않음        ← 채택
c  로그 없음                        0행 로그(1번)와 일관성이 깨지고 사후 조사 정보를 잃음
```

**b 를 택한 이유**

- 경보가 아니라 **사실로 남긴다.** refresh 쪽 탐지 로그와 시간을 맞추면 그 family 에서 무슨 일이 있었는지 재구성할 수 있다
- 3-3-A 의 `already used` / `already used (race)` 분리, 1번의 "0행은 `info`" 와 같은 기준 — **응답은 하나로, 사유는 로그에서 나눈다**
- 로그아웃 경로가 `RefreshTokenRevocationService` 를 부를 이유가 완전히 사라진다. 1번의 "서비스 메서드는 재사용하지 않는다"와 맞물린다

**로그아웃 조회가 만나는 다섯 경우** — 모두 **200 + 삭제 쿠키**로 끝나고 로그 사유만 다르다. 사유 문구는 구현 시 정한다.

```
쿠키 없음        → 무효화할 대상 없음
해시 불일치      → 무효화할 대상 없음
living           → family 무효화 (1 행)
used / revoked   → family 무효화 (보통 0 행, race 면 1 행)
만료             → family 무효화 (무해)
```

로그에는 원문 토큰을 남기지 않고 `familyId` 까지만 남긴다 (기존 기준).

#### 5단계 결정 완료 — 구현 시작 가능 (2026-09-22)

```text
경로 / 쿠키 Path   POST /api/auth/logout + Path=/api/auth       ✅
1  무효화 단위     family, 0 행이어도 200 (멱등)                 ✅
2  CSRF            잔여 위험 수용 + logout permitAll             ✅
3  옛 토큰 로그아웃  탐지 아님, info + 사유 구분                  ✅
```

구현 중 확인할 것은 각 결정의 "대가 / 확인할 것" 과 "구현 시 함께 고칠 것" 에 적어두었다 — 쿠키 생성 추출(발급·삭제 `Path` 일치), 옛 `Path` 쿠키 수동 삭제, `Path` 변경 후 refresh 회귀, 던지지 않는 조회, `SecurityConfig` CSRF 주석.

### 완료 — 5-1 쿠키 `Path` 를 `/api/auth` 로 (2026-09-22)

`AuthController.addRefreshTokenCookie` 의 `.path("/api/auth/refresh")` → `.path("/api/auth")` 한 줄. 로그아웃 엔드포인트는 아직 없다.

**왜 로그아웃보다 먼저인가.** `Path` 를 바꾸지 않은 채 로그아웃을 만들면 쿠키가 안 실려도 "무효화할 대상 없음" 으로 200 이 나온다(1번 멱등 결정). **쿠키 누락이 겉보기 성공으로 숨는 조합**이라 쿠키 경로를 먼저 따로 검증했다. 2단계를 3단계보다 먼저 끝낸 것과 같은 기준.

쿠키 생성 추출은 하지 않았다. 사용처가 둘(발급·삭제)이 되는 5-2 가 추출할 자리다 (1521줄 기준).

**검증 (사용자 확인)** — 옛 쿠키(`Path=/api/auth/refresh`) 수동 삭제 → 로그인 → `POST /api/auth/refresh` **200.**

#### 짚은 것 — 옛 쿠키를 안 지우면 4단계 탐지가 사용자를 튕긴다

쿠키의 정체성은 **이름 + `Domain` + `Path`** 다. 새 `Path` 로 발급해도 옛 쿠키를 덮지 않고 공존한다.

```
재로그인        새 쿠키(Path=/api/auth) 추가 → 옛 쿠키와 공존
1회차 refresh  둘 다 실림. 더 긴 Path(옛 쿠키)가 앞 (RFC 6265 권고, Chrome 동작)
                @CookieValue 는 첫 값을 읽음 → 옛 family 를 회전
                응답 Set-Cookie(Path=/api/auth)는 새 쿠키를 덮음. 옛 쿠키는 남고 값은 used
2회차 refresh  또 옛 쿠키가 앞 → already used → revokeFamily → 401
```

버그 없이도 두 번째 refresh 에서 튕긴다. 개발 환경이라 수동 삭제로 충분하다.

**운영 중이었다면** — 운영자는 사용자 브라우저의 쿠키를 직접 지울 수 없고(`HttpOnly` 라 프론트 JS 도 불가) **서버 응답 헤더로만** 정리할 수 있다.

- DB 에서 옛 토큰을 전부 revoke 해도 해결되지 않는다. 죽은 옛 쿠키가 계속 앞에 실려 401 이 된다 — **원인이 서버 상태가 아니라 클라이언트의 쿠키 중복**이기 때문이다
- 옛 쿠키 삭제 헤더(`Path=/api/auth/refresh; Max-Age=0`)를 로그인·refresh 응답에 함께 보내고 만료 기간(14일) 이상 유지 후 제거
- 쿠키 이름 변경(`refreshToken_v2`) — 옛 쿠키는 읽히지 않고 만료로 사라진다. 대가는 전원 1회 재로그인. 실무에서는 이름 변경 + 옛 쿠키 삭제를 함께 쓰는 경우가 많다
- `Clear-Site-Data: "cookies"` 는 모든 쿠키를 지우는 비상 수단
- **쿠키의 식별 속성(이름·`Path`·`Domain`) 변경은 배포 한 번으로 끝나지 않는다.** DB 스키마 변경처럼 전환 기간과 정리 단계가 필요하다. 이번에는 도입하지 않는다

#### 부수 효과 (미검증) — PowerShell 에서 쿠키가 버려지던 문제

.NET `CookieContainer`(`Invoke-RestMethod`)는 요청 경로가 `Path` 로 시작하지 않는 쿠키를 버린다. 전에는 `/api/auth/login` 응답의 `Path=/api/auth/refresh` 가 버려졌으나, 이제 `/api/auth` 는 `/api/auth/login` 의 접두사라 받아들여질 것이다. **직접 확인하지는 않았다.**

#### 정리 — Swagger 설명 (5-1)

로그인·refresh 설명의 `Path=/api/auth/refresh` 를 `Path=/api/auth` 로 고치고, refresh 설명에 "일반 API(`/api/projects` 등)에는 실리지 않는다"를 넣었다. 위 .NET 주의 문단은 걷어냈다.

#### 남은 것

- `SecurityConfig.java` CSRF 주석 근거 1번("쿠키가 실리는 경로가 `Path=/api/auth/refresh` 하나뿐")이 이제 틀린 문장이다 — 2번 결정의 "구현 시 함께 고칠 것". 5-2 에서 `permitAll` 추가와 함께 고친다
- 다음: **5-2 로그아웃 엔드포인트**

### 완료 — 5-2 로그아웃 엔드포인트 (2026-09-22)

```text
5-2-A  엔드포인트 뼈대: 쿠키 수신 확인 + 삭제 쿠키 + permitAll (DB 는 건드리지 않음)   ✅ 완료
5-2-B  DB 무효화: 예외 없는 조회 + revokeFamily + 사유별 로그                           ✅ 완료
```

**나눈 이유.** 로그아웃은 무슨 일이 있어도 200 이다(1번 멱등 결정). 쿠키 미수신 / `permitAll` 누락 / 삭제 쿠키 `Path` 오류가 전부 겉보기 성공이 된다. DB 무효화까지 한 번에 붙이면 "행이 안 죽었다"는 증상 하나에 원인 후보(쿠키가 안 왔다 / 조회가 틀렸다 / SQL 이 틀렸다)가 겹친다. **HTTP·브라우저 쪽을 먼저 닫는다.**

A 가 끝난 상태는 설계에서 피하려던 "브라우저에서만 지워지는 로그아웃"이지만 **의도한 중간 상태**다 — 3-3-A 의 "갱신할 때마다 로그아웃"과 같은 방식. A 의 대조군(DB 행이 아직 살아 있음)이 B 를 하는 이유 그 자체다.

#### 결정 — 쿠키 생성 추출 형태: 컨트롤러 안의 private 빌더 하나 (2026-09-22, 사용자 결정)

**추출의 목적은 쿠키의 식별 속성을 한 곳에서만 정의하는 것이다.** 쿠키에는 삭제 명령이 없다 — 같은 쿠키를 `Max-Age=0` 으로 덮어쓰는 것이 삭제다.

```
이름 / Domain / Path   필수 일치. 쿠키의 정체성 — 하나라도 다르면 다른 쿠키로 공존한다 (5-1 과 같은 원리)
Secure                 영향 있음. Secure 가 아닌 응답은 Secure 쿠키를 덮어쓰지 못한다
                       → 운영에서 Secure 를 켤 때 삭제 쪽만 빠지면 삭제가 조용히 실패한다
HttpOnly / SameSite    일치 판정에 쓰이지 않지만 맞춰둔다
```

검토한 선택지:

```
A  private 메서드 둘(add / expire)이 각자 ResponseCookie 를 만듦
   → 속성이 두 벌. 추출 이유가 사라진다. 한쪽만 고치면 삭제가 조용히 실패하고 200 이라 드러나지 않는다
B  컨트롤러 안의 private 빌더 하나 — refreshTokenCookie(String value, Duration maxAge)   ← 채택
   발급 (rawToken, 만료 기간) / 삭제 ("", Duration.ZERO)
C  별도 @Component (RefreshTokenCookieFactory)
   → AuthProperties 가 컨트롤러에서 빠지고 단독 테스트 가능. 그러나 쓰는 클래스는 여전히 AuthController 하나
```

**B 를 택한 이유**

- 목적(속성을 한 벌로)은 B 로 완전히 달성된다. 기준은 **`ResponseCookie.from(...)` 이 한 번만 등장하는가**다. 호출부에 이름 있는 메서드(`add...` / `expire...`)를 둘지는 취향
- 1521줄의 "별도 팩토리는 과하다"의 기준은 **쿠키를 만드는 클래스 수**였다. 호출은 늘었지만 클래스는 하나라 판단이 바뀔 이유가 없다 (`ProjectService` 를 interface 로 나누지 않은 것과 같은 기준)
- **C 로 갈 시점은 다른 클래스가 쿠키를 만들어야 할 때다** (필터 / 예외 핸들러가 삭제 쿠키를 내려야 하는 경우 등). 미리 만들지 않는다

**주의 — 삭제는 반드시 `Duration.ZERO`.** `ResponseCookie` 의 음수 `maxAge` 는 "세션 쿠키(브라우저를 닫을 때까지 유지)"라는 정반대 의미다. 음수를 넣으면 로그아웃했는데 쿠키가 브라우저 종료까지 산다. 5-2-A 확인 항목 "응답에 `Max-Age=0`" 이 이것을 잡는다.

#### 5-2-A 확인할 것

1. 로그인 후 `POST /api/auth/logout` → 200, 서버 로그에 쿠키 수신됨
2. 응답 `Set-Cookie` 에 `Path=/api/auth; Max-Age=0`
3. 브라우저 Application > Cookies 에서 `refreshToken` 사라짐
4. 로그아웃 후 `POST /api/auth/refresh` → 401 (`cookie missing`) — 쿠키가 사라졌다는 서버 측 증거
5. **대조군** — DB 에서 그 family 의 행이 아직 살아 있음 (`used_at` / `revoked_at` NULL). A 의 한계이자 B 의 이유

#### 결정 — 로그아웃 응답은 `ApiResponse<Void>` + 200 (2026-09-22, 사용자 결정)

`ApiResponse.success(null)` → `{"success": true, "data": null, "error": null}`. Project / Task 의 insert·update·delete 와 같은 형태이며 새 규칙이 아니다.

- 돌려줄 데이터가 없다. 1번 결정으로 무효화 결과(0 행 / 1 행)는 응답에서 드러내지 않는다
- **204 가 아닌 이유** — 204 는 body 를 가질 수 없어 `ApiResponse` 봉투가 사라진다. 기존 delete 들도 200 + 봉투다. 모든 컨트롤러가 `ApiResponse` 를 반환한다는 기준을 유지한다

#### 5-2-A 구현 — 세 단계 (2026-09-22)

```text
1  쿠키 빌더 추출 (동작 변화 없음)          ✅
2  POST /logout 핸들러 (삭제 쿠키)          ✅
3  SecurityConfig permitAll + CSRF 주석    ✅
```

1단계를 따로 둔 이유: 동작을 바꾸지 않는 리팩터링을 먼저 닫아야 로그아웃을 붙인 뒤 쿠키가 이상할 때 원인이 추출인지 로그아웃인지 갈린다.

**리뷰에서 걸린 것 — 모두 "200 인데 틀린" 종류였다**

```text
1단계  빌더를 추가만 하고 기존 체인을 그대로 둠 → ResponseCookie.from 두 벌
       검증이 새 코드를 한 줄도 타지 않아 "통과해도 증거가 아닌" 상태 (3-2 의 교훈과 같다)
1단계  private 빌더 파라미터에 @CookieValue → 해석 주체가 없는 애노테이션. 들어오는 값/나가는 값을 혼동시킨다
1단계  발급 쪽에 Duration.ofDays(0) → 로그인 즉시 쿠키 삭제. 회전 응답이 기존 쿠키까지 지운다
2단계  삭제 쿠키를 만들고 addHeader 하지 않음 → 200 + 쿠키 남음
2단계  required=false 인데 refreshToken.isEmpty() → 쿠키 없으면 NPE 500
2단계  getHeader(refreshToken) → 응답 헤더를 "토큰 값" 이름으로 조회. 삭제 쿠키 미전송
2단계  발급 쿠키(요청 토큰 + 14일)를 붙임 → 로그아웃이 쿠키 수명을 연장
3단계  permitAll 에 메서드 미지정 → 뒤이어 POST /api/auth/** 한 줄로 합침
       → 기록된 결정("/api/auth/** 를 통째로 열지 않는다")과 충돌. POST /api/auth/xyz 가 401 이 아니라 404 로 확인됨
       → 네 줄(signup / login / refresh / logout, 모두 POST)로 되돌림
```

2단계의 세 번 반복은 같은 원인이었다 — **"만들기"와 "붙이기"가 떨어져 있어 무엇을 붙이는지 매번 다시 맞춰야 했다.** 발급 쪽이 한 번도 틀리지 않은 것은 `addRefreshTokenCookie` 가 둘을 묶고 있었기 때문이다. 삭제 헬퍼로 묶는 것은 권했으나 채택하지 않았다(두 줄이 발급 쪽과 같은 모양이라 읽기에는 문제없음). 삭제 쿠키를 내려야 하는 곳이 또 생기면 그때 묶는다.

**메서드를 지정해야 하는 이 경로만의 이유** — `SameSite=Lax` 는 GET 최상위 이동에는 쿠키를 싣는다. 누군가 `@GetMapping("/logout")` 을 추가하면 `<a href>` 하나로 CSRF 가 된다. 메서드를 지정해 두면 그 GET 은 401 로 막혀 한 번은 의식하게 된다. 2번 결정의 "크로스사이트는 Lax 가 막는다"는 **POST 라서** 성립하는 근거다.

**`SecurityConfig` CSRF 주석 갱신** (2번 결정의 "구현 시 함께 고칠 것") — 근거 1번을 `Path=/api/auth` 기준으로, 근거 2번에 "Lax 는 GET 최상위 이동에는 싣는다 → 쿠키를 읽는 핸들러는 POST 만"을 추가, 근거 3번을 refresh 전용으로 한정하고 logout 을 4번(잔여 위험 수용)으로 분리, "다시 재판단할 시점" 문장을 재판단 날짜로 대체.

#### 검증 기록 — 5-2-A (2026-09-22 14:08, curl)

```text
로그인                          200  Path=/api/auth; Max-Age=1209600
refresh (회귀)                  200
쿠키로 로그아웃                  200  Set-Cookie: refreshToken=; Path=/api/auth; Max-Age=0
로그아웃 뒤 쿠키 파일            refreshToken 0 개
로그아웃 뒤 refresh              401  cookie missing
쿠키 없이 로그아웃               200  (required=false 검증)
Bearer garbage 로 로그아웃       200  (JWT 필터가 컨텍스트만 비우고 통과 — 985줄 결정이 값을 낸 자리)
GET /api/auth/logout             401  (POST 만 열림)
POST /api/auth/xyz               401  (한 줄 설정일 때는 404)
DB 대조군                        로그아웃 뒤에도 family 행 living — A 의 의도한 한계
```

#### 5-2-B 구현 (2026-09-22)

```text
1  RefreshTokenService.revoke(rawToken) — 예외 없는 조회 + revokeFamily + 사유 로그   ✅
2  UserService.logout 위임 + 컨트롤러 연결 (무효화 → 삭제 쿠키 순)                  ✅
```

**1단계 — `revoke`**

- 조회는 `findLiving` 과 공유(`findByTokenHash`)하되 **판단은 따로** 둔다. `findLiving` 은 다섯 실패에서 던지고 `used` 에서 탐지까지 돌리지만, 로그아웃은 다섯 모두 정상 경로다
- **guard clause** — "없으면 기록하고 `return`" 을 위에서부터 쌓는다. 각 guard 를 지날 때마다 보장(rawToken 비-null → 행 비-null)이 누적되어 아래쪽은 null 을 걱정하지 않는다. `findLiving` 과 같은 구조이며 차이는 `throw` 대신 `return` 한 단어 — **실패를 예외로 보는가 정상 경로로 보는가가 코드에서 이 한 단어로 나타난다**
- 무효화는 **`refreshTokenMapper.revokeFamily` 직접 호출** (탐지용 `RefreshTokenRevocationService` 는 쓰지 않음 — warn 경보). `familyId` 는 새로 만들지 않고 조회한 행에서 꺼낸다. `UUID.randomUUID()` 를 쓰면 0 행 + 200 + 로그 success 로 완전히 숨는다
- 사유는 `findLiving` 과 같은 순서(revoked → used → expired → living)로 문자열 하나를 고르는 체인. 무효화 호출은 체인 밖에 한 번. 행 상태는 SELECT 시점 값이라 무효화 전후 어디서 판단해도 같다
- 로그 한 줄: `logout: reason={}, familyId={}, revoked={}` — **사유 + 연결 키(familyId, refresh 탐지 로그와 대조) + 행 수("living 인데 0 행" 같은 숨는 버그를 잡는 유일한 수단)**
- **`@Transactional` 없음** — 쓰기가 UPDATE 하나라 원자적이다. SELECT ~ UPDATE 사이에 다른 탭 refresh 가 끼어도 family 기준이라 끼어든 새 토큰까지 죽는다. 경계 필요 여부는 "쓰기가 몇 개인가, 중간 상태가 문제인가"로 판단한다

리뷰에서 걸린 것: rawToken null → `hash` 안의 `getBytes` NPE / 행 null → `getFamilyId` NPE (둘 다 500 + 무효화를 먼저 부르면 삭제 쿠키도 안 나감) / `revokeFamily` 반환값을 버리고 `success` 로그 (0 행에도 success) / 사유·familyId 누락 / 문구에 `logout:` 접두사 없음.

**2단계 — 연결 (세 결정)**

- **`UserService.logout` 을 거친다** — login / reissue 와 같은 경로. `AuthController` 의 협력자는 `UserService` 하나로 유지. 위임 메서드는 감싸는 쪽의 트랜잭션 설정을 물려받는다는 점 확인(`UserService` 에 클래스 수준 `readOnly` 없음)
- **무효화 → 삭제 쿠키 순서.** 정상 경로에서는 순서 무관(`revoke` 가 던지지 않음). 차이는 DB 장애 시뿐이다 — 예외 전에 붙인 `Set-Cookie` 는 에러 응답에도 실린다(3-3-C 에서 확인). 삭제 먼저면 쿠키는 사라지고 행은 살아 **다시 시도할 수단이 없다.** 무효화 먼저면 500 + 쿠키 유지로 **드러나고 재시도 가능**하다. "쿠키 삭제는 항상"(1번)은 정상 결과(0 행 포함)에 대한 것이고 예외와는 다른 이야기다
- 5-2-A 의 `present / not present` 컨트롤러 로그와 `@Slf4j` 를 제거 — 검증용 비계였고, 남기면 한 요청에 로그가 두 줄이 된다

#### 검증 기록 — 5-2-B (2026-09-22 15:08, curl)

```text
[1] 정상 로그아웃                     200  logout: reason=living,  familyId=d8b8…, revoked=1
[2] 로그아웃 전 복사해 둔 쿠키로 refresh  401  Refresh failed: revoked
[3] 같은 사본으로 다시 로그아웃         200  logout: reason=revoked, familyId=d8b8…, revoked=0
[4] 회전 후 옛 R1 으로 로그아웃        200  logout: reason=used,    familyId=1ff1…, revoked=1   (warn 없음)
[4b] 그 뒤 현재 R2 로 refresh          401  Refresh failed: revoked
[5] 쿠키 없음 / 엉터리 쿠키            200  logout: not exist cookie / logout: not found
[6] 회귀 — 옛 R1 으로 refresh          401  refresh token reuse detected: familyId=9b13…, revoked=1
[7] 로그아웃 5 회                      logout: 로그 정확히 5 줄 (요청당 1 줄)

DB
  92  d8b8  revoked   ← [1]
  93  1ff1  used      ← [4] 회전으로 소진된 R1
  94  1ff1  revoked   ← [4] 옛 R1 로그아웃이 R2 를 죽임
  95  9b13  used      ← [6] 회전으로 소진된 R1
  96  9b13  revoked   ← [6] 재사용 탐지가 R2 를 죽임
```

- **[2] 가 5-2-A 와의 차이다.** A 에서는 복사해 둔 쿠키가 살아 있었다. 이제 탈취된 사본까지 막힌다
- **[4] 와 [6] 이 3번 결정의 짝이다.** 같은 옛 토큰이 logout 에서는 `reason=used`(사실), refresh 에서는 `reuse detected`(경보). DB 결과(94, 96)는 같다 — "차이는 로그뿐"이 그대로 나왔다
- **[4] 의 `revoked=1` 은 1번 결정 ①의 증거다.** id 기준이었다면 R1 은 이미 used 라 0 행이고 R2 가 살아남았다
- **[3] 의 `revoked=0` + 200 이 멱등성이다.** 행 수 로그가 "아무것도 안 죽였다"를 드러낸다

#### 정리 — Swagger 설명 (5단계)

로그아웃 `@Operation` 을 새로 썼다 — family 단위 무효화 + 쿠키 삭제, 쿠키만 보는 permitAll(만료·엉터리 Access Token 도 거절하지 않음), 항상 200(멱등, 사유는 서버 로그에만), 옛 토큰 로그아웃은 탐지 아님, DB 장애 시 500 + 쿠키 유지(재시도 가능), 이미 발급된 Access Token 은 최대 30분 유효(프론트가 메모리에서 버려야 함). refresh 는 `summary` 에서 단계 번호를 빼고 "로그아웃 부재(5단계)" 문단을 "로그아웃 후 복사해 둔 쿠키도 401" 로 바꿨다. `@Tag` 설명에 토큰 갱신 / 로그아웃을 추가했다.

### 완료 — 5단계 로그아웃 / Refresh Token 항목 (2026-09-22)

```text
1  V4 테이블 + 발급 (로그인 시 쿠키)          ✅
2  쿠키가 브라우저에 붙는 것 확인              ✅
3  회전 (/api/auth/refresh)                  ✅
4  재사용 탐지 (family 일괄 무효화)           ✅
5  로그아웃 (무효화 + 쿠키 삭제)              ✅  5-1 Path / 5-2-A 뼈대 / 5-2-B DB 무효화
```

**`Refresh Token (HttpOnly Cookie) + 로그아웃` 항목이 완료됐다.** 설계에서 범위 밖으로 둔 것은 그대로 남는다 — 만료 행 정리 스케줄러(TODO), 프론트의 동시 갱신 묶기(Part B → 2026-09-22 Phase 4 에서 구현), 부분 유니크 인덱스로 "family 당 living 하나" 불변식을 DB 가 강제하는 것(도입하지 않음).

Phase 2 는 끝나지 않았다. 다음 항목은 `[Phase 2-A] projects.owner_id (V5 Migration) + Ownership 검사` 다. → **완료. 아래 참조.**

### 완료 — Phase 2-A Ownership (2026-09-22)

사용자 요청으로 V5 SQL 과 Ownership 구현은 Claude Code 가 작성했다 (CLAUDE.md "사용자가 명시적으로 요청한 경우에만 백엔드 코드를 작성한다").

```text
V5 Migration — projects.owner_id                    ✅
생성 시 소유자 기록 (Access Token 기준)               ✅
Project 조회 / 수정 / 삭제 Ownership 검사             ✅
Task 접근 — 부모 Project 규칙을 따름                  ✅
ADMIN 정책 — 전체 접근                               ✅
```

#### 결정 — V5 (2026-09-22, 사용자 결정: 추천대로)

```text
① 기존 행 소유자   ADMIN 으로 백필 (여럿이면 MIN(id)). Project 가 있는데 ADMIN 이 없으면 SET NOT NULL 에서 실패 — 조용히 틀린 소유자보다 멈추는 쪽
② ON DELETE        지정 안 함 (NO ACTION = Project 를 가진 사용자는 삭제 거부). 사용자 삭제 기능이 없고 CASCADE 는 연쇄 삭제
③ 인덱스           idx_projects_owner_id. PostgreSQL 은 FK 에 인덱스를 자동으로 만들지 않는다
```

순서는 V3 과 같다 — nullable 추가 → 백필 → `SET NOT NULL` → 제약. **V5 는 적용됐으므로 수정하지 않는다** (Flyway checksum). 바꿀 것은 V6 로.

V5 직후 `POST /api/projects` 가 500(`owner_id` not-null 위반)인 것을 확인했다 — 스키마가 막아주고 있다는 증거이자 다음 작업(생성 시 소유자 기록)의 이유.

#### 결정 — Ownership 구현 (2026-09-22, "그냥 구현해줘" 에 따라 추천 기본값으로 진행)

- **남의 리소스는 404 (403 아님).** 없는 것과 남의 것을 같은 `PROJECT_NOT_FOUND` / `TASK_NOT_FOUND` 로 응답한다. 구분해 응답하면 남의 리소스가 **존재한다**는 사실을 알려준다. 목록에서도 안 보이므로 일관된다. 구분은 서버 로그(`project access denied: projectId, userId, ownerId`)에만 남긴다 — Refresh Token 의 "응답은 하나로, 사유는 로그에서" 와 같은 기준
- **ADMIN 은 전체 접근 (조회 / 수정 / 삭제).** ADMIN 이 수정해도 소유자는 바뀌지 않는다 — `update` SQL 이 `OWNER_ID` 를 건드리지 않는다
- **접근 규칙은 한 곳 — `ProjectService.findAccessibleOrThrow(id, user)`.** 로드맵 Phase 2-A 의 "Controller 에 권한 검사를 흩뿌리지 않는다". Task 는 소유자를 따로 두지 않고 이 메서드를 거친다(`TaskService` 가 `ProjectMapper` 대신 `ProjectService` 를 의존). 판단 재료는 도메인(`Project.isOwnedBy`, `AuthUser.isAdmin`)
- **소유자는 Access Token 에서만.** `ProjectRequest` 에 `ownerId` 필드를 두지 않는다. Jackson 은 모르는 필드를 에러 없이 버리므로 body 로 위조해도 들어갈 자리가 없다. `toDomain()` 은 요청 필드만 변환하고 소유자는 서비스가 채운다
- **목록 필터링은 SQL 에서.** `findAll` / `findAllByOwnerId` 두 쿼리로 나눴다. "ownerId 가 null 이면 전체" 한 쿼리로 합치지 않은 이유 — 실수로 null 이 넘어가는 순간 **전체가 노출**된다. Task 목록은 `JOIN PROJECTS ... WHERE P.OWNER_ID = ?`
- **Task 수정은 두 번 검사한다.** 현재 Task 에 접근 가능(`TASK_NOT_FOUND`) + 옮겨 갈 Project 에 접근 가능(`PROJECT_NOT_FOUND`). 후자가 없으면 자기 Task 를 남의 Project 로 옮겨 넣을 수 있다
- 서비스 시그니처는 `AuthUser` 를 받는다(`Long` 이 아니라). ADMIN 판단에 role 이 필요하다
- `ProjectResponse` 에 `ownerId` 는 넣지 않았다. 필요해지면 추가한다
- `ProjectMapper.existsById` 는 쓰는 곳이 없어져 제거했다

#### 검증 기록 (2026-09-22 15:26, curl — 사용자 A / B, ADMIN 은 테스트 계정을 psql 로 승격)

```text
생성 — A 가 body 에 ownerId=B 위조          200, DB owner = A (위조 무시)
목록 — A / B / ADMIN                         A: 자기 것만 / B: 자기 것만 / ADMIN: 전체(백필된 1~4 포함)
A → B 의 Project  GET / PUT / DELETE         404 PROJECT_NOT_FOUND ×3 (없는 id 와 같은 응답)
A → 자기 Project  GET                        200
ADMIN → B 의 Project  GET / PUT              200 / 200, DB owner 는 B 그대로
Task — A 가 자기 Project 에 생성              200
Task — A 가 B 의 Project 에 생성              404 PROJECT_NOT_FOUND
Task — B 가 A 의 Task  GET / PUT / DELETE     404 TASK_NOT_FOUND ×3
Task — A 가 자기 Task 를 B 의 Project 로 이동  404 PROJECT_NOT_FOUND, DB project_id 그대로
Task — A / ADMIN GET                         200 / 200
Task 목록 — A / B / ADMIN                     포함 / 미포함 / 포함
회귀 — 토큰 없음 401 / USER → /api/admin 403 / ADMIN → /api/admin 200
서버 로그 — 거절 8 건 모두 project access denied: projectId, userId, ownerId 로 기록
gradlew test                                 통과
```

### 완료 판단 — Phase 2 (2026-09-22)

로드맵 §4-A Phase 2 의 검증 항목:

```text
인증되지 않은 요청            → 401                 ✅ (Spring Security 설정 / JWT 검증 필터, 이번 회귀에서도 재확인)
인증됐지만 권한 없음           → 403                 ✅ (Authorization, 이번 회귀에서도 재확인)
다른 사용자의 Project 접근     → Ownership 검사 실패  ✅ (Phase 2-A, 404 로 응답)
ADMIN                         → 관리자 기능 접근 가능 ✅ (Authorization / Phase 2-A)
```

`남은 작업` 의 모든 항목이 ✅ 다. **Phase 2 는 완료 조건을 충족했다고 판단한다.** Phase 전환(Phase 3 — Task 핵심 CRUD / Search / Filter / Sort)은 **사용자 승인 후**에 한다.

범위 밖으로 남긴 것 — 만료 refresh 행 정리 스케줄러(TODO), 프론트 동시 갱신 묶기(Part B → 2026-09-22 Phase 4 에서 구현). 이 검증들은 curl 로 한 것이며, 테스트 코드로 고정하는 것(§3.1 "401 / 403 / Ownership 위반 / ADMIN 접근을 각각 테스트로 고정")은 Phase 4 Integration Test / Testcontainers 범위다.

### 해결 — 평문 비밀번호가 로그에 남던 문제

로그인 1단계 검증 중 발견했다. **회원가입에서 비밀번호 검증에 실패하면 사용자가 보낸 평문이 그대로 로그에 남았다.**

```text
WARN o.s.w.s.m.m.a.ExceptionHandlerExceptionResolver - Resolved [...
  Field error in object 'signupRequest' on field 'password':
  rejected value [test123];        ← 평문 비밀번호
```

`MethodArgumentNotValidException`의 메시지에는 거부된 값이 통째로 들어 있고, Spring의 `ExceptionHandlerExceptionResolver`가 처리한 예외를 `WARN`으로 남기면서 그것을 출력한다.

**MyBatis 해시 노출과 같은 구조가 두 번째로 반복됐다.** 흘리는 주체가 우리 코드가 아니라 프레임워크라는 점, 그리고 실제 요청을 돌려보기 전에는 드러나지 않는다는 점이 같다.

```text
결정      평문 비밀번호 / 비밀번호 해시 / 발급된 토큰은 절대 남기지 않는다
1차 위반  MyBatis ==> Parameters 가 BCrypt 해시를 출력
2차 위반  Spring 예외 리졸버가 rejected value 로 평문을 출력
```

발동 조건이 나쁘다. **비밀번호 검증에 실패할 때만** 찍히므로, 사용자가 오타를 냈거나 다른 사이트 비밀번호를 잘못 입력했을 때 그 값이 남는다.

**대응 — 순서가 중요했다**

```text
1. 우리 핸들러에 로그를 먼저 추가한다
2. 그다음 프레임워크 리졸버를 ERROR로 올린다
```

2번을 먼저 하면 400/404의 원인이 로그에서 통째로 사라진다. 지금까지 404가 로그에 보였던 것은 이 리졸버 덕분이었으므로, **끄는 순간 관측이 후퇴한다.** 그래서 "확인이 필요한 것"에 있던 세 핸들러의 로그 누락(A안)을 이 참에 함께 처리했다.

`MethodArgumentNotValidException` 핸들러는 이미 응답용으로 만들고 있던 `fields`를 그대로 재사용한다.

```text
남긴다        field + message      "password: 크기가 8에서 72 사이여야 합니다"
남기지 않는다  rejectedValue        ← 이것이 평문 비밀번호다
```

`ValidationError`가 `field`와 `message`만 담으므로 **값을 담을 경로 자체가 없다.** 실수로 새어나갈 여지를 구조가 막는다.

**검증 (실제 요청, 2026-08-20)**

```text
[목표]
짧은 비밀번호로 회원가입   → 400, "Validation failed: [password: 크기가 8에서 72...]"
로그 전체에서 test123 검색 → 0건                                          ✅
로그 전체에서 $2a$ 검색    → 0건                                          ✅

[리졸버를 끈 대가 회복]
GET /api/projects/999999   → 404, "Project not found: 999999"             ✅
GET /api/tasks/999999      → 404, "Task not found: 999999"                ✅

[대조군 — 끈 것이 그것뿐인지]
ExceptionHandlerExceptionResolver 로그  → 0건                             ✅
GET /api/nonexistent       → 404, "No resource found: ..."                ✅
DELETE /api/auth/signup    → 405, "Method not supported: ..."             ✅
POST /api/auth/login 실패  → 401, "Login failed: nosuchuser"              ✅
```

**대조군이 다시 핵심이었다.** 리졸버 로그가 0건이라는 것만으로는 "의도한 것만 껐다"와 "필요한 로그까지 죽였다"를 구분할 수 없다. 자체 로그를 가진 핸들러 넷이 모두 살아 있어야 설정이 정확히 겨냥됐음이 증명된다.

### 도입 — Swagger UI (springdoc-openapi)

**로드맵에 명시된 적이 없는 항목이다.** 금지 목록(Redis / Broker 등)에도 없고 도입 시점도 정해져 있지 않은, 로드맵이 다루지 않는 개발 도구다. 회원가입/로그인을 브라우저에서 직접 호출해 검증하기 위해 도입했다.

```text
springdoc-openapi-starter-webmvc-ui:2.8.13
/swagger-ui.html · 스펙은 /api-docs
```

- **검증 제약이 스펙에 자동 반영된다.** `@Size` / `@Pattern` / `@NotBlank`가 `minLength` / `pattern` / `required`로 나간다. 문서를 따로 관리하지 않아도 코드와 어긋나지 않고, 반대로 어노테이션을 빠뜨리면 문서에도 안 나오므로 검증 누락을 드러내는 도구이기도 하다
- **`AccessLogFilter`가 swagger 요청을 제외한다.** 페이지 한 번에 정적 리소스를 십수 건 요청하므로, 그대로 두면 액세스 로그에서 실제 API 요청이 묻힌다
- **`@Schema(example)`이 필요하다.** example이 없으면 Swagger UI가 `pattern` 정규식을 역으로 실행해(RandExp) 무작위 문자열을 생성한다. `^[^A-Z]*$`처럼 부정 문자 클래스면 읽을 수 없는 예시가 나온다
- **운영 노출 여부는 프로파일 도입 시점에 정리한다.** 지금은 무조건 켜져 있다. `UserMapper` 로그 레벨과 같은 항목이며, Docker/CI(Phase 4~5)에서 프로파일을 나눌 때 `springdoc.api-docs.enabled: false`를 함께 옮긴다
    - **2026-08-21 추가 — 끌 곳이 두 군데가 된다.** Spring Security에서 `/swagger-ui/**`, `/api-docs/**`를 `permitAll`로 열기로 했으므로, 운영에서는 springdoc 설정과 Security 경로 허용을 **함께** 닫아야 한다. 한쪽만 닫으면 스펙은 막혔는데 경로는 열려 있거나 그 반대가 된다

### Phase 1에서 미룬 항목 중 이 Phase에서 처리할 것

- `GlobalExceptionHandler`에 Unauthorized(401) / Forbidden(403) 추가
    - Spring Security의 인증/인가 실패는 필터 단계에서 발생해 `@RestControllerAdvice`를 타지 않는다. `AuthenticationEntryPoint` / `AccessDeniedHandler`로 `{success, data, error}` 봉투를 맞추는 설계가 필요하다
    - **401은 완료 (2026-08-26)** — `JwtAuthenticationEntryPoint`. 403(`AccessDeniedHandler`)은 결정대로 Authorization 단계에서 다룬다
- ~~`RequestIdFilter`의 `@Order`가 Spring Security 기본값(-100)보다 앞이라는 전제를 실제 401 응답으로 검증한다~~ — **완료 (2026-08-26).** 401 응답 헤더에 `X-Request-Id`가 붙는 것을 확인했다 (아래 "완료 — Spring Security 설정" 참조)
- ~~`AccessLogFilter`가 로그인 요청의 body / query string을 남기지 않는다는 전제를 실제 로그로 검증한다~~ — **완료 (2026-08-21).** 로그인 응답의 Access Token까지 포함해 확인했다. 필터에 body를 읽는 경로 자체가 없다 (위 "완료 — 로그인 2단계" 참조)

## Phase 1 완료 기록 (Backend 기반)

**완료.** 아래는 Phase 1에서 내린 결정과 그 근거다. 이후 Phase에서 같은 판단을 반복하지 않기 위해 남긴다.

- DTO — Request / Response 분리, `toDomain()` / `from()` 변환은 DTO가 담당
- Validation — Project / Task Request에 Bean Validation 적용
    - `@NotNull` / `@NotBlank` / `@Size` (길이 상한은 DB 컬럼과 일치)
    - `@AssertTrue` 메서드로 `startDate` ~ `endDate` 교차 검증
    - Controller의 `@RequestBody`에 `@Valid`
- 전역 예외 처리 — `GlobalExceptionHandler` (`@RestControllerAdvice`)
    - `PROJECT_NOT_FOUND` / `TASK_NOT_FOUND` → 404
    - `VALIDATION_FAILED` → 400, 실패한 필드 목록을 `fields`에 포함
    - `INVALID_REQUEST` → 400, 역직렬화 실패 (enum·날짜·JSON 문법)
    - `INTERNAL_ERROR` → 500, 응답에는 고정 문구만 내보내고 스택트레이스는 로그에만
    - 오류 응답 형식을 `ErrorResponse(code, message, fields)` 하나로 통일
    - Unauthorized / Forbidden은 Phase 2, Conflict는 해당 도메인 예외가 생기는 시점에 추가
- `{success, data, error}` 응답 형식 통일
    - `ApiResponse<T>` (`success` / `data` / `error`), 팩토리는 `success(data)` / `error(errorResponse)`
    - Controller 10개가 `ApiResponse<T>`를 직접 반환. 성공은 200이므로 `ResponseEntity`를 쓰지 않는다
    - `GlobalExceptionHandler`는 상태 코드를 지정해야 하므로 `ResponseEntity<ApiResponse<Void>>` 유지
    - HTTP 상태 코드와 `success` 값을 항상 일치시킨다 (200 + `success:false` 같은 조합을 만들지 않는다)
    - Frontend: 봉투 타입을 `src/lib/api.ts`에 두고 두 store가 import, `api.get<ApiResponse<T>>()`로 타입 검증
- Structured Logging / Request ID
    - `RequestIdFilter` (`filter/`) — `OncePerRequestFilter`, `@Order(HIGHEST_PRECEDENCE + 10)`
        - 요청마다 `X-Request-Id`를 읽고, 없거나 형식이 어긋나면 UUID 생성
        - 외부 입력 검증: `[a-zA-Z0-9-]{1,64}` (`Pattern` 상수로 1회 컴파일). 검증 실패는 거부가 아니라 새 UUID로 대체
        - `MDC.put` → `try` / `finally`의 `MDC.remove`로 스레드 재사용 오염 방지
        - 응답 헤더 세팅은 `doFilter()` 호출 전 (응답 커밋 후 헤더 유실 방지)
        - `@Order`를 Spring Security 기본값(-100)보다 앞에 둔다. Phase 2의 401도 추적 대상이기 때문
    - `AccessLogFilter` (`filter/`) — `@Order(HIGHEST_PRECEDENCE + 20)`, RequestIdFilter보다 안쪽이어야 MDC가 채워진 상태로 로깅됨
        - 요청당 2줄 (`-->` 시작 / `<--` 종료), method · uri · status · 소요시간
        - 소요시간은 `System.nanoTime()` (벽시계 `currentTimeMillis()` 아님)
        - 종료 로그는 `finally`에서 남긴다. 예외로 끝난 요청도 기록되어야 하기 때문
        - query string · request body는 로그에 남기지 않는다 (Phase 2 로그인 요청 대비)
    - 로그 패턴 — `application.yml`의 `logging.pattern.console`에 `%X{requestId:-system}`
        - `logback-spring.xml` / JSON 인코더는 도입하지 않는다. 로그 수집기(Loki)는 Observability 단계 범위
        - 로그 레벨: `root: INFO`, `com.jiralite.backend: DEBUG`
    - 로그 레벨 정책 — 4xx는 `WARN` + 메시지만, 5xx는 `ERROR` + 스택트레이스. "ERROR 검색 = 진짜 문제"가 성립하도록 유지한다
    - 5xx 응답 body에 `requestId` 포함
        - `ErrorResponse`에 `requestId` 추가. `@JsonInclude(NON_NULL)` 덕에 4xx 응답 JSON은 그대로 유지된다
        - 팩토리 `internalError(code, message, requestId)` — `fields`는 내부 오류에 의미가 없으므로 파라미터에서 제외
        - 4xx는 클라이언트가 스스로 고칠 수 있으므로 ID를 넣지 않는다
        - `WebConfig`에 `.exposedHeaders("X-Request-Id")` — 없으면 브라우저 JS가 응답 헤더를 읽지 못한다
        - Frontend: `ApiError.requestId?: string` (옵셔널)
- Phase 1-B Flyway — `schema.sql` 중심 DB 관리를 Migration으로 전환
    - `flyway-core` + `flyway-database-postgresql` 두 개를 추가. Flyway 10부터 DB별 모듈이 분리되어 core만으로는 PostgreSQL을 다루지 못한다
    - `db/migration/V1__init.sql` — 기존 `schema.sql`의 `projects` / `tasks` 정의를 그대로 옮겼다
    - `CREATE TABLE IF NOT EXISTS`에서 `IF NOT EXISTS`를 제거했다. 중복 실행은 이력 테이블이 막으므로 불필요하고, 남겨두면 이력 없이 테이블만 있는 상태에서 조용히 성공해 문제를 감춘다
    - 기존 `resources/schema.sql` 삭제. 실행되지 않는 파일을 남겨두면 어느 쪽이 스키마의 정의인지 모호해진다
    - `baseline-on-migrate`를 쓰지 않는다. 개발 DB를 볼륨째 비우고 V1부터 적용하는 방식을 선택했다
        - baseline은 운영 DB에 Flyway를 나중에 얹을 때 쓰는 옵션이다. 지금처럼 처음부터 만들 수 있는 단계에서 켜두면 마이그레이션이 실행되지 않아도 기동이 성공해 버린다
    - `spring.sql.init` 설정이 없어 `schema.sql`은 원래부터 실행된 적이 없었다 (`sql.init.mode` 기본값 `embedded`, PostgreSQL은 대상 아님). 지금까지의 스키마는 수동 실행 결과였고, Flyway 전환으로 재현 가능해졌다
- Spring 표준 예외 처리 추가 — catch-all이 삼키던 것을 분리
    - `NoResourceFoundException` → 404 `NOT_FOUND`
    - `HttpRequestMethodNotSupportedException` → 405 `METHOD_NOT_ALLOWED`
    - 둘 다 `WARN` + 메시지만. 응답 메시지에 요청 경로/메서드를 에코하지 않는다

### Phase 1 완료 조건 충족 내역

(`PROJECT_ROADMAP.md` §4-A Phase 1 / Phase 1-A / Phase 1-B)

```text
DTO (Request / Response 분리)                  ✅
Validation                                     ✅
@RestControllerAdvice 전역 예외 처리           ✅
{success, data, error} 응답 형식 통일          ✅
Structured Logging / Request ID                ✅
Phase 1-A Persistence 전략 (MyBatis 중심)      ✅
Phase 1-B Flyway                               ✅
```

Phase 1의 예외 처리 대상 중 Unauthorized / Forbidden은 Phase 2에서, Conflict는 해당 도메인 예외가 실제로 생기는 시점에 추가한다. 지금 시점에 던질 주체가 없어 미구현인 것이며 Phase 1의 미완료 항목으로 보지 않았다.

## 확인이 필요한 것

- **운영 `JWT_SECRET`은 랜덤 바이트여야 한다.** 현재 개발용 secret은 읽을 수 있는 영어 문구이고, `@Size(min = 32)`는 길이만 보므로 이것을 통과시킨다 (위 "완료 — 로그인 2단계" 참조).
    - 랜덤 바이트를 환경변수로 전달하려면 보통 base64로 인코딩한다. 그런데 지금 `JwtTokenProvider`는 `secret.getBytes(UTF_8)`이라 **base64 문자열을 디코딩하지 않고 문자 그대로 취급**한다. 동작은 하지만 "64바이트 랜덤 키"를 넣었다고 생각한 것과 실제 키가 달라진다. 운영 키를 도입하는 시점에 인코딩 규약을 정해야 한다
    - Swagger 운영 노출 / `UserMapper` 로그 레벨과 같은 묶음이다. Docker/CI(Phase 4~5)에서 프로파일을 나눌 때 함께 정리한다

- **`GlobalExceptionHandler`의 NotFound 로그 문구에 접두사가 두 번 찍힌다.** 예외 메시지에 이미 접두사가 들어 있다.

    ```text
    WARN - Project not found: Project not found: 999999
    WARN - Task not found: Task not found: 999999
    ```

    `InvalidCredentialsException`은 `super(loginId)`로 바꿔 해결했지만, 이 두 예외는 `e.getMessage()`가 **응답 body에도** 쓰이므로 같은 방법을 쓸 수 없다(`{"message": "999999"}`가 되어 버린다). 핸들러 쪽 로그 문구를 바꾸는 것이 맞다. 로그만 지저분한 문제라 급하지 않다.

- **프로젝트 삭제가 500을 낼 수 있다.** `tasks.project_id`에 `ON DELETE`가 지정돼 있지 않아, 소속 Task가 있는 프로젝트를 삭제하면 FK 제약 위반이 난다. `DataIntegrityViolationException` 핸들러가 없어 catch-all로 떨어져 500이 된다. 사용자 입력이 만든 예상 가능한 실패가 서버 오류로 나가는 셈이다. 아래 "해소된 항목"의 TOCTOU와 같은 계열이며, Conflict 매핑을 설계할 때 함께 다룬다.

- **`@ExceptionHandler(Exception.class)` 가 Spring 의 4xx 성 예외를 전부 500 으로 만든다.** catch-all 이 있는 구조에서는 프레임워크가 던지는 클라이언트 오류를 하나씩 명시적으로 받지 않으면 서버 오류로 나간다. `MethodArgumentNotValidException` / `HttpMessageNotReadableException` / `HttpRequestMethodNotSupportedException` 을 그때그때 추가해온 것이 그 목록이고, `MissingRequestCookieException` 도 3-1 검증에서 같은 방식으로 발견됐다(위 "완료 — Refresh Token 3-1" 참조). 아직 안 걸린 것이 남아 있다 — `MissingServletRequestParameterException`, `MethodArgumentTypeMismatchException`(`/api/projects/abc` 같은 요청) 등. 하나씩 붙일지 `ResponseEntityExceptionHandler` 상속으로 한 번에 덮을지 판단이 필요하다. 위 "프로젝트 삭제가 500을 낼 수 있다"와 같은 계열이다.

- **시각 컬럼이 `TIMESTAMP`(타임존 없음)라 저장값이 절대 시각을 갖지 않는다.** 값의 의미가 "쓸 때의 세션 타임존"에 의존하고 그 정보는 어디에도 남지 않는다. 현재 앱이 쓴 값은 KST 이고 `psql`(UTC)에서 보면 9시간 다르다. 그래서 만료 판정을 SQL `NOW()` 로 묶어 우회하고 있으나(위 "확정 — 만료 판정의 위치" 참조), **우회일 뿐 해소가 아니다.** 배포 타임존이 바뀌면 기존 행의 해석이 통째로 어긋나고, 증상이 예외가 아니라 조용히 틀린 값이라 발견이 늦다. 근본 해법은 `TIMESTAMPTZ` 로의 전환이지만 `users` / `projects` / `tasks` 의 시각 컬럼과 기준이 갈라지므로 **세 테이블을 같은 기준으로** 가야 한다. UUID PK 를 `users` 만 바꾸지 않기로 한 것과 같은 자리다.

- `@AssertTrue` 교차 검증의 오류 `field`가 메서드명에서 유래한 `endDateAfterStartDate`로 나간다. 실제 입력 필드명(`endDate`)과 달라 화면에서 입력창을 특정할 수 없다. UX 단계(Part B / Phase F5)에서 프론트 매핑을 두거나 클래스 레벨 커스텀 제약으로 `field`를 직접 지정해야 한다.

- **`AccessLogFilter`가 필터에서 예외가 나가면 실제와 다른 상태 코드를 남긴다.** `finally`에서 `response.getStatus()`를 읽는 시점에 예외가 통과 중이라 상태가 아직 200이다. 클라이언트는 401(또는 500)을 받았는데 액세스 로그에는 `<-- GET /api/projects 200`이 남는다. 3단계에서 예외를 삼키며 JWT 경로에서는 사라졌지만, **다른 필터에서 예외가 나가면 그대로 재현된다.** Observability 단계에서 이 로그로 에러율을 집계하면 그대로 틀린다. (위 "완료 — JWT 검증 필터 3단계" 참조)

- **ERROR dispatch 구간에서 `requestId` MDC가 유실된다.** 필터에서 예외가 나가면 `RequestIdFilter`의 `finally`가 Tomcat의 ERROR dispatch보다 먼저 돌아 MDC를 지운다. 그 결과 스택트레이스와 `/error` 처리 로그가 전부 `[system]`으로 남는다. 응답 헤더의 `X-Request-Id`를 들고 온 문의를 추적할 때 **정작 원인인 스택트레이스가 검색에 안 잡힌다.** 위 `AccessLogFilter` 건과 같은 뿌리(필터 예외 → ERROR dispatch)이므로 함께 다룬다.

- **파일 로그에는 `requestId`가 찍히지 않는다.** `logging.pattern.console`만 설정돼 있고 `logging.pattern.file`이 없어 파일은 Spring 기본 패턴을 쓴다. 콘솔로만 보는 동안은 드러나지 않다가 파일 로그로 디버깅할 때 걸린다. Structured Logging을 정리하는 시점에 두 패턴을 같이 정의한다.

## 해소된 항목

- **`GlobalExceptionHandler`의 세 핸들러가 로그를 남기지 않던 문제** (2026-08-19 발견) — **A안으로 해결** (2026-08-20)
    - `ProjectNotFoundException` · `TaskNotFoundException` · `MethodArgumentNotValidException` 세 곳에 `log.warn` 추가
    - 별도로 처리하려던 항목이지만, 평문 비밀번호 노출 대응에서 `ExceptionHandlerExceptionResolver`를 꺼야 했고 **끄는 순간 404 로그가 사라지므로** 함께 처리할 수밖에 없었다
    - B안(기대되는 4xx는 로깅하지 않는다)은 택하지 않았다. 리졸버를 끈 이상 아무도 남기지 않게 되어 관측이 후퇴한다
    - `VALIDATION_FAILED`는 이제 어떤 필드가 왜 실패했는지 로그에 남는다. 값은 남지 않는다
- `TaskService`가 존재하지 않는 `projectId`를 검증하지 않아 FK 위반이 500으로 나가던 문제 — **해결**
    - `ProjectMapper.existsById()` 추가 (`SELECT EXISTS(SELECT 1 ...)`). 존재 여부만 필요하므로 `findById` 재사용 대신 전용 쿼리를 만들었다
    - `TaskService`가 `ProjectMapper`를 직접 주입받는다. `ProjectService`를 거치면 존재 확인만 필요한데 `ProjectResponse` DTO를 만들어 버리고, 서비스 간 순환 참조 위험이 생긴다
    - `insert()` / `update()` 양쪽에서 검증하고 `ProjectNotFoundException`(404)을 던진다. 새 예외를 만들지 않았다
    - `update()`의 검사 순서는 `findByIdOrThrow(id)` → `validateProjectExists(projectId)`. 경로의 리소스가 body의 참조보다 먼저다. Task와 Project가 모두 없으면 `TASK_NOT_FOUND`가 나간다
    - 결과: 클라이언트 입력 실수가 더 이상 서버 `ERROR` 로그와 스택트레이스를 만들지 않는다
- **남은 틈 (의도적으로 처리하지 않음)** — 확인과 INSERT/UPDATE 사이에 프로젝트가 삭제되면 여전히 FK 위반 → 500이 된다 (TOCTOU)
    - 이 틈까지 막으려면 `DataIntegrityViolationException`을 409 `CONFLICT`로 매핑해야 한다
    - 지금 넣지 않은 이유: 실제로 관측된 문제가 아니고, Project 삭제 시 Task가 남는 경우 등 다른 제약 위반 시나리오와 함께 설계하는 편이 낫다
    - `PROJECT_ROADMAP.md` §4-A Phase 1의 예외 처리 대상 중 Conflict가 여기에 해당한다
- catch-all `@ExceptionHandler(Exception.class)`가 Spring 표준 예외를 삼키는 문제 — **사실로 확인 후 해결**
    - `GET /api/nonexistent` → `NoResourceFoundException`이 500 + 스택트레이스 50줄로 나갔다
    - `DELETE /api/projects` → `HttpRequestMethodNotSupportedException`이 500으로 나갔다
    - 개별 `@ExceptionHandler` 2개를 추가해 해결. Spring이 더 구체적인 타입의 핸들러를 우선하므로 catch-all은 그대로 두었다
    - `ResponseEntityExceptionHandler` 상속은 선택하지 않았다. 응답 body가 `ProblemDetail` 형식이 되어 `{success, data, error}` 봉투와 어긋나기 때문. 예외 종류가 늘어 개별 핸들러 관리가 부담이 되면 그때 재검토한다

## 검증 기록 (Structured Logging / Request ID)

실제 요청 로그로 확인한 항목:

```text
요청 1건의 모든 로그(액세스 로그 · MyBatis SQL · 예외)에 동일한 requestId  ✅
연속 요청의 requestId가 서로 다름 (MDC 정리 동작)                         ✅
X-Request-Id 헤더를 보내면 그 값이 로그와 응답에 그대로 사용됨            ✅
예외로 끝난 요청(404)도 액세스 로그 종료 줄에 status가 기록됨             ✅
GET /api/nonexistent → 404, DELETE /api/projects → 405                    ✅
5xx 응답 body의 error.requestId = 응답 헤더 = 로그의 값                   ✅
4xx 응답 body에 requestId 필드가 빠짐 (@JsonInclude(NON_NULL) 동작)       ✅
400 검증 실패 응답에 fields는 있고 requestId는 없음 (두 필드가 독립)      ✅
Access-Control-Expose-Headers: X-Request-Id 가 응답에 포함됨              ✅
브라우저 JS에서 X-Request-Id 헤더를 읽을 수 있음 (localhost:5173 콘솔)   ✅
```

검증하지 않은 항목 없음.

`projectId` 검증 (실제 요청으로 확인):

```text
POST /api/tasks  projectId=99999            → 404 PROJECT_NOT_FOUND, ERROR 로그 없음  ✅
PUT  /api/tasks/5  projectId=99999          → 404 PROJECT_NOT_FOUND                   ✅
    (existsById에 99999가 전달되고 TaskMapper.update는 실행되지 않음)
PUT  /api/tasks/99999  projectId=99999      → 404 TASK_NOT_FOUND (검사 순서)          ✅
POST /api/tasks  projectId=1                → 200                                     ✅
```

## 검증 기록 (Flyway)

`docker compose down -v` → `up -d` → `bootRun` 후 실제 DB 조회로 확인:

```text
 version | description | type |    script    |  checksum  | success
---------+-------------+------+--------------+------------+---------
 1       | init        | SQL  | V1__init.sql | -150009175 | t

public | flyway_schema_history | table
public | projects              | table
public | tasks                 | table
```

```text
type = SQL (BASELINE 아님) → 마이그레이션이 실제로 실행됨        ✅
checksum이 채워짐                                                ✅
빈 DB에서 projects / tasks가 V1으로 생성됨                       ✅
```

전환 중 실제로 겪은 실패 (기록해 둘 가치가 있음):

```text
증상   flyway_schema_history는 생겼는데 type이 BASELINE이었다
원인   V1__init.sql이 파일이 아니라 디렉터리로 만들어져
       (db/V1__init.sql/schema.sql) Flyway가 찾은 마이그레이션이 0개였다
       locations도 db/migration이 아니라 db/ 를 가리키고 있었다
왜 조용했나
       baseline-on-migrate: true 때문에 "적용할 것이 없는데 테이블은 있다"
       상황에서 기동이 실패하지 않고 baseline stamp만 찍혔다
추가 함정
       Flyway는 baseline 버전 이하의 마이그레이션을 건너뛴다.
       baseline-version: 1이 찍힌 뒤에는 파일명을 고쳐도 V1이 실행되지 않는다
해결   파일 경로 수정 + baseline 옵션 제거 + 볼륨째 DB 재생성
교훈   기동 실패는 신호다. 그 신호를 끄는 옵션을 기본으로 켜두지 않는다
```

참고 — Part B에서 오류 화면을 만들 때 주의할 점:

```text
axios는 응답 헤더 키를 소문자로 정규화한다.
  res.headers['x-request-id']   ← 이렇게 읽어야 한다
  res.headers['X-Request-Id']   → undefined
```

## 현재 작업 순서 (Part A)

```text
Backend 기반          ✅ 완료
  ↓
인증 / 인가          ✅ 완료 (2026-09-22)
  ↓
Task 핵심 CRUD / Search / Filter / Sort   ✅ 완료 (2026-09-22)
  ↓
Pagination                                ✅ 완료 (2026-09-22)
  ↓
Integration Test / Testcontainers         ✅ 완료 (2026-09-22)
  ↓
Docker                                    ✅ 완료 (2026-09-23)
  ↓
CI/CD (Jenkins / Kubernetes / Argo CD)    ← 현재 Phase (Phase 5, Part A 의 마지막)
                                             2026-09-22 로드맵 변경 (§2 조정 기록)
```

## Part A 완료 조건

`PROJECT_ROADMAP.md` §3.1의 검증 항목이 통과하면 Part A 완료로 본다. 화면이나 부가 기능의 완성도는 판단 기준이 아니다.

```text
Testcontainers 기반 Integration Test 통과
  (인증 / 인가 / Ownership / CRUD / 검색 / Pagination)
401 / 403 / Ownership 위반 / ADMIN 접근이 각각 테스트로 고정됨
Docker Compose로 전체 환경이 한 번에 실행됨
Jenkins Pipeline이 Build → Test → Image Push → Manifest 갱신까지 통과하고, Argo CD Sync 후 Smoke Test 통과
하나의 요청을 Request ID로 로그에서 추적 가능
```

반대로 위 항목이 끝나지 않은 상태에서는 다음 프로젝트로 넘어가지 않는다.

## 다음 프로젝트

```text
Part A 완료 후 → Feature Flag Platform
```

## 현재 제외된 범위

다음 기능은 Part B 항목이다. 전체 프로젝트를 모두 완료한 뒤 Jira Lite로 돌아와서 구현한다. (`PROJECT_ROADMAP.md` §4-B)

- Kanban
- Dashboard
- UX
- Tag
- Checklist
- Activity

다음 기술은 이후 프로젝트의 범위이며 지금 도입하지 않는다. (`PROJECT_ROADMAP.md` §9)

- Redis
- Message Broker
- Distributed Lock
- API Gateway
- Observability 스택 (OpenTelemetry / Prometheus / Grafana)

**Kubernetes / Argo CD 는 2026-09-23 부터 제외 범위가 아니다** — 현재 Phase(5)의 범위다. (`PROJECT_ROADMAP.md` §2 조정 기록 2026-09-22) 단 HPA / 다중 서비스 Ingress 라우팅 / Resource Limit 튜닝은 §3.6 의 범위이며 지금 도입하지 않는다.

## 이 문서의 갱신 기준

```text
Phase 변경 / 작업 완료      → CURRENT_PHASE.md 수정
로드맵 순서나 범위 변경     → PROJECT_ROADMAP.md 수정
                             (§2 "순서는 절대적이지 않다" 기준으로 판단)
```
