# plc_rest_gateway — PLC 중계 미들웨어

클라이언트의 PLC 읽기/쓰기 HTTP 요청을 받아 PLC 게이트웨이로 전달하는 중계 서버입니다.
PLC 값을 500ms 주기로 읽어 캐싱해 두고, 읽기 요청에는 캐시 값을 우선 응답합니다.

- Java 21 / Spring Boot 3.5.12 / Netty 4.1 / Gradle 8.14 (버전은 `gradle/libs.versions.toml`)
- DB 없음. 소켓·스케줄 구성은 코드에 고정, 주소/포트는 실행 옵션으로 받음
- PLC 읽기 대상은 `plc.ini` 에 정의
- Docker 이미지로 빌드·실행 (로컬 JDK / Gradle 불필요)

## 빌드

```powershell
docker build -t plc_rest_gateway .
```

## 실행

```powershell
docker run -d --name plc_rest_gateway -p 8123:8123 -p 8129:8129 -e PLC_IP=192.168.0.121 -e PLC_PORT=5000 plc_rest_gateway
```

| 옵션 | 기본값 | 설명 |
|---|---|---|
| `PLC_IP` | `127.0.0.1` | PLC 게이트웨이 IP |
| `PLC_PORT` | `5000` | PLC 게이트웨이 포트 |
| `PLC_MID_PORT` | `8123,8129` | 클라이언트 요청을 받을 포트 목록 |
| `WRITEABLE_IP` | `127.0.0.1,10.166.134.238,10.166.134.237,10.166.134.239` | WRITE 를 PLC 로 전달할 클라이언트 IP 목록 |
| `RANGEALIAS` | `READ_FLAG` | 변경 이력 큐 대상 RANGEALIAS 목록 |

옵션은 `-e` 또는 이미지 이름 뒤의 프로그램 인자(`--PLC_IP=...`)로 넘깁니다. 지정하지 않으면 기본값이 쓰입니다.
기본값은 `src/main/resources/application-dev.properties` 에 있습니다.

> 컨테이너 안의 `127.0.0.1` 은 컨테이너 자신입니다. 같은 PC 의 게이트웨이는 `PLC_IP=host.docker.internal` 로 지정합니다.

## 문서

실행 옵션, plc.ini, API 는 [USAGE.md](USAGE.md) (또는 [USAGE.html](USAGE.html)) 를 참고하세요.
