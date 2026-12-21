# ---------- build ----------
FROM maven:3.8.8-eclipse-temurin-8 AS build
WORKDIR /src

# pom.xml 만 먼저 복사해 의존성 캐시 (pom.xml 이 안 바뀌면 재사용)
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q -DskipTests package

# ---------- runtime ----------
FROM eclipse-temurin:8-jre
WORKDIR /app

# PLC_IP, PLC_PORT, PLC_MID_PORT, WRITEABLE_IP, RANGEALIAS 는 이미지에 넣지 않는다.
# 실행하는 쪽(docker run -e / compose / k8s)에서 넘기고, 안 넘기면 properties 기본값이 쓰인다.
ENV TZ=Asia/Seoul \
    JAVA_OPTS=""

COPY --from=build /src/target/plc_rest_gateway.jar app.jar
# IniConfig가 작업 디렉터리(user.dir = /app)에서 읽는다
COPY plc.ini .

# middleware 기본 포트 (PLC_MID_PORT를 바꾸면 -p도 맞출 것). 웹 서버는 띄우지 않는다(WebApplicationType.NONE)
EXPOSE 8123
# logback LOG_HOME=./log
# VOLUME ["/app/log"]

# docker run ... 이미지 --plc.request.ip=x 처럼 뒤에 붙인 인자는 그대로 프로그램 인자로 전달
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar \"$@\"", "--"]
