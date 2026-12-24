# ---------- build ----------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src

# Gradle wrapper + 빌드 스크립트만 먼저 복사해 의존성 캐시 (빌드 파일이 안 바뀌면 재사용)
COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
COPY settings/libs.versions.toml ./settings/
# Windows 에서 CRLF 로 체크아웃된 경우 대비
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew \
 && ./gradlew --no-daemon -q dependencies > /dev/null

COPY src ./src
RUN ./gradlew --no-daemon -q bootJar

# ---------- runtime ----------
FROM eclipse-temurin:21-jre
WORKDIR /app

# PLC_IP, PLC_PORT, PLC_MID_PORT, WRITEABLE_IP, RANGEALIAS 는 이미지에 넣지 않는다.
# 실행하는 쪽(docker run -e / compose / k8s)에서 넘기고, 안 넘기면 properties 기본값이 쓰인다.
ENV TZ=Asia/Seoul \
    JAVA_OPTS=""

COPY --from=build /src/build/libs/plc_rest_gateway.jar app.jar
# IniConfig가 작업 디렉터리(user.dir = /app)에서 읽는다
COPY plc.ini .
COPY entrypoint.sh /entrypoint.sh
# 비루트(1000) 실행. 로그 파일 위치(./log)만 쓰기 허용 — K8s에서는 로그를 stdout으로만 낸다(SPRING_PROFILES_ACTIVE=dev,k8s)
RUN sed -i 's/\r$//' /entrypoint.sh && chmod 755 /entrypoint.sh \
 && (getent group 1000 >/dev/null || groupadd -g 1000 app) \
 && (getent passwd 1000 >/dev/null || useradd -u 1000 -g 1000 -M -d /app -s /usr/sbin/nologin app) \
 && mkdir -p /app/log && chown 1000:1000 /app/log
USER 1000:1000

# middleware 기본 포트 (PLC_MID_PORT를 바꾸면 -p도 맞출 것). 웹 서버는 띄우지 않는다(WebApplicationType.NONE)
EXPOSE 8123
# logback LOG_HOME=./log
# VOLUME ["/app/log"]

# docker run ... 이미지 --plc.request.ip=x 처럼 뒤에 붙인 인자는 그대로 프로그램 인자로 전달(entrypoint.sh)
ENTRYPOINT ["/entrypoint.sh"]
