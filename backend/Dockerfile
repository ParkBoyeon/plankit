# syntax=docker/dockerfile:1

# ---------- 1단계: 빌드 ----------
# JDK 가 필요한 건 컴파일할 때뿐이다. 이 단계의 결과물 중 jar 하나만 다음 단계로 넘어간다.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

# Gradle 설정을 소스보다 먼저 복사한다 — 소스만 바뀐 빌드에서 이 레이어들은 캐시를 그대로 쓴다.
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle

# 소스는 가장 나중에 — 가장 자주 바뀌는 것이 가장 아래에 있어야 위쪽 캐시가 살아남는다.
COPY src src

# bootJar — 실행 가능한 jar 하나만 만든다. 테스트는 컴파일도 실행도 하지 않는다(테스트는 CI 에서 따로).
# Gradle 캐시(~/.gradle)는 cache mount 로 빌드 사이에 재사용한다 — 의존성을 매번 다시 받지 않는다.
RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew bootJar --no-daemon

# ---------- 2단계: 실행 ----------
# JRE 만 있는 이미지. 소스 / Gradle / JDK 는 이 이미지에 들어가지 않는다.
FROM eclipse-temurin:21-jre
WORKDIR /app

# 컨테이너 기본 시간대는 UTC 다. 컬럼이 TIMESTAMP(타임존 없음)이고 NOW() 가 세션 시간대를 따르는데,
# JDBC 드라이버가 세션 시간대를 JVM 시간대로 맞추므로 — 로컬 bootRun(KST)과 컨테이너(UTC)가
# 같은 DB 에 9시간 어긋난 시각을 섞어 쓴다. 로컬과 같은 기준으로 맞춘다.
ENV TZ=Asia/Seoul

# root 로 실행하지 않는다 — 앱이 뚫려도 컨테이너 안에서 root 권한을 얻지 못하게.
RUN groupadd --system app && useradd --system --gid app app
USER app

COPY --from=build /workspace/build/libs/*.jar app.jar

EXPOSE 8092
ENTRYPOINT ["java", "-jar", "app.jar"]
