#!/bin/sh
# K8s: OpenBao가 넣어 준 /vault/secrets/config(export 문)를 읽고 실행한다. 파일이 없으면(docker compose 등) 그냥 실행한다.
# set -x를 쓰지 않는다 — 설정 값이 로그에 찍힌다.
set -a
# shellcheck disable=SC1091
[ -f /vault/secrets/config ] && . /vault/secrets/config
set +a

# docker run ... 이미지 --plc.request.ip=x 처럼 뒤에 붙인 인자는 그대로 프로그램 인자로 전달
# shellcheck disable=SC2086
exec java $JAVA_OPTS -jar /app/app.jar "$@"
