# syntax=docker/dockerfile:1

# ---------- 1단계: 빌드 ----------
# Node 가 필요한 건 빌드할 때뿐이다. 이 단계의 결과물 중 dist/ 만 다음 단계로 넘어간다.
FROM node:24-alpine AS build
WORKDIR /app

# 의존성 파일을 소스보다 먼저 복사한다 — 소스만 바뀐 빌드에서 이 레이어는 캐시를 그대로 쓴다.
# npm install 이 아니라 npm ci: lock 파일 그대로 설치하고, package.json 과 어긋나면
# 조용히 맞추는 대신 실패한다. 이미지는 재현 가능해야 한다.
#
# .npmrc 도 함께 복사해야 한다 — legacy-peer-deps=true 가 들어 있고, lock 파일이 그 설정으로
# 만들어졌다. 빼먹으면 oxlint / eslint-plugin-oxlint 의 peer 충돌로 npm ci 가 ERESOLVE 로 죽는다.
COPY package.json package-lock.json .npmrc ./
RUN --mount=type=cache,target=/root/.npm npm ci

# 소스는 가장 나중에 — 가장 자주 바뀌는 것이 가장 아래에 있어야 위쪽 캐시가 살아남는다.
COPY . .

# type-check 는 이미지 빌드에서 돌리지 않는다(Step 1 에서 테스트를 뺀 것과 같은 판단 —
# 이미지 빌드는 검증 단계가 아니다. Phase 5 CI 에서 별도 stage 로 돌린다).
RUN npm run build-only

# ---------- 2단계: 서빙 ----------
# 런타임에 Node 는 필요 없다. Vue 는 브라우저에서 돈다. 서버가 할 일은 파일을 내려주는 것뿐이다.
FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html

EXPOSE 80
