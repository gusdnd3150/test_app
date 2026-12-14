# PLC 중계 미들웨어 사용 가이드

클라이언트의 PLC 읽기/쓰기 HTTP 요청을 받아 PLC 게이트웨이로 전달하는 중계 서버입니다.
주기적으로 PLC 값을 읽어 캐싱해 두고, 읽기 요청에는 캐시 값을 우선 응답하여 PLC 부하를 줄입니다.

- Java 21 / Spring Boot 3.5.12 / Netty 4.1 (웹 서버 없이 `WebApplicationType.NONE` 으로 기동)
- **Docker 이미지로 빌드·실행합니다.** 로컬에 JDK / Gradle 이 없어도 됩니다.
- **DB 를 사용하지 않습니다.** 소켓·스케줄 구성은 코드(`CustomSocketServiceImpl`)에 고정되어 있고, 주소/포트는 컨테이너 실행 옵션으로 받습니다.
- PLC 읽기 대상은 `plc.ini` 에 정의합니다.

---

## 1. 동작 구조

```
 클라이언트 ──HTTP──▶ [RES_SERVER :8123, :8129 ...] ──▶ requestClient
                                                     ├─ COMMAND=READ  → 캐시 응답 or PLC 직접 요청
                                                     ├─ COMMAND=WRITE → 허용 IP만 PLC 로 전달, 그 외는 [DONE] 응답
                                                     └─ 그 외         → PLC 로 그대로 전달

 스케줄(500ms) ──▶ schPlcRequest ──▶ [REQ_CLIENT → PLC_IP:PLC_PORT] ──응답──▶ requestServerResponse
                     plc.ini 의 RANGE 전부 READ 요청                         ├─ mainCaching (최신값 캐시)
                                                                             └─ subCaching  (RANGEALIAS 대상 변경 이력 큐)
```

| 구분 | 설명 |
|---|---|
| RES_SERVER | 클라이언트 요청을 받는 HTTP 서버 소켓. `PLC_MID_PORT` 의 포트마다 `0.0.0.0:<포트>` 로 하나씩 열림 (기본 `8123`, `8129`) |
| REQ_CLIENT | 스케줄 읽기 요청을 PLC 게이트웨이로 보내는 HTTP 클라이언트 소켓 (`PLC_IP:PLC_PORT`) |
| 직접 전달 | 캐시를 쓰지 않는 요청(직접 READ, WRITE 등)도 같은 `PLC_IP:PLC_PORT` 로 보냄 |

> 게이트웨이 주소는 `PLC_IP` / `PLC_PORT` **한 곳만** 바꾸면 스케줄 요청과 직접 전달 모두에 반영됩니다.

---

## 2. 컨테이너 구성

```
/app/
 ├─ app.jar      # 애플리케이션
 └─ plc.ini      # PLC 읽기 대상 정의 (필수, 없으면 기동 실패)
```

- 작업 디렉터리는 `/app` 이며, `plc.ini` 는 이 경로 기준으로 읽습니다.

---

## 3. 이미지 빌드

저장소 루트(Dockerfile 이 있는 폴더)에서 실행합니다. Gradle 빌드(`./gradlew bootJar`)는 컨테이너 안에서 수행됩니다.

```powershell
docker build -t plc_rest_gateway .
```

- 처음 빌드할 때는 Gradle 과 의존성을 내려받느라 시간이 걸립니다. `build.gradle` / `gradle/libs.versions.toml` 이 바뀌지 않으면 다음 빌드부터는 캐시를 재사용합니다.
- 의존성 버전은 `gradle/libs.versions.toml` 에서 관리합니다.
- 이미지에는 **실행 옵션 값이 들어 있지 않습니다.** 값은 컨테이너를 띄울 때 넘깁니다. ([4장](#4-실행))
- 소스나 `plc.ini` 를 바꾸면 다시 빌드합니다. (`plc.ini` 만 바꿀 때는 [4.4](#44-주의-사항) 의 마운트 방식도 가능)

---

## 4. 실행

### 4.1 docker run

```powershell
docker run -d --name plc_rest_gateway --restart unless-stopped -p 8123:8123 -p 8129:8129 -e PLC_IP=192.168.0.121 -e PLC_PORT=5000 plc_rest_gateway
```

| 옵션 | 설명 |
|---|---|
| `-p 8123:8123 -p 8129:8129` | `PLC_MID_PORT` 의 포트를 모두 열어 줌 |
| `-e KEY=VALUE` | 실행 옵션 전달 ([4.2](#42-실행-옵션)) |
| `--restart unless-stopped` | 비정상 종료나 재부팅 시 자동 재시작 |

### 4.2 실행 옵션

| 옵션 | 프로퍼티 | 기본값 | 설명 |
|---|---|---|---|
| `PLC_IP` | `plc.request.ip` | `127.0.0.1` | PLC 게이트웨이 IP (스케줄 요청 + 직접 전달) |
| `PLC_PORT` | `plc.request.port` | `5000` | PLC 게이트웨이 포트 |
| `PLC_MID_PORT` | `middlware.port` | `8123,8129` | 클라이언트 요청을 받을 포트 목록 (쉼표 구분, 포트마다 서버 소켓 생성) |
| `WRITEABLE_IP` | `plc.write.accept.ip` | `127.0.0.1,10.166.134.238,10.166.134.237,10.166.134.239` | WRITE 를 실제로 PLC 에 전달할 클라이언트 IP 목록 (쉼표 구분) |
| `RANGEALIAS` | `plc.que.rangealias` | `READ_FLAG` | 변경 이력 큐(서브 캐싱) 대상 RANGEALIAS 목록 (쉼표 구분) |
| `JAVA_OPTS` | | (빈 값) | JVM 옵션 (메모리, `-D` 등) |

지정하지 않은 옵션은 기본값이 쓰입니다. 값을 넘기는 방법은 아래 모두 가능하며, 위쪽이 우선합니다.

| 방법 | 예 |
|---|---|
| 프로그램 인자 (이미지 이름 뒤) | `docker run ... plc_rest_gateway --PLC_IP=192.168.0.121` |
| `JAVA_OPTS` 의 `-D` | `-e JAVA_OPTS="-DPLC_IP=192.168.0.121"` |
| 환경변수 | `-e PLC_IP=192.168.0.121` |
| 미지정 | 위 표의 기본값 |

JVM 메모리 설정 예

```powershell
docker run -d --name plc_rest_gateway -p 8123:8123 -p 8129:8129 -e PLC_IP=192.168.0.121 -e "JAVA_OPTS=-Xms512m -Xmx512m -XX:MaxDirectMemorySize=256m" plc_rest_gateway
```

### 4.3 docker compose

저장소 루트의 `docker-compose.yml` 로 이미지 빌드와 실행을 한 번에 합니다.

```powershell
docker compose up -d --build
```

- 옵션 값은 `docker-compose.yml` 의 `environment` 를 직접 고치거나, 실행하는 쉘의 환경변수로 덮어씁니다. 지정하지 않으면 기본값이 쓰입니다.

```powershell
$env:PLC_IP="192.168.0.121"; $env:PLC_PORT="5000"; docker compose up -d
```

| 작업 | 명령 |
|---|---|
| 중지·삭제 | `docker compose down` |
| 옵션 변경 반영 | `docker compose up -d` (바뀐 컨테이너만 다시 만듦) |
| 소스 변경 반영 | `docker compose up -d --build` |

### 4.4 주의 사항

- 컨테이너 안에서 `127.0.0.1` 은 **컨테이너 자신**입니다. 같은 PC(호스트)에서 도는 게이트웨이에 붙으려면 `PLC_IP=host.docker.internal`, 다른 장비면 실제 IP 를 넣습니다.
- `PLC_MID_PORT` 를 바꾸면 `-p` 포트 매핑도 같이 맞춰야 합니다.
- Docker 포트 매핑을 거치면 컨테이너가 보는 클라이언트 IP 가 실제 IP 와 다를 수 있습니다. (예: 호스트에서 접속 시 `172.17.0.1` 등) WRITE 허용 판단에 영향을 주므로, 기동 후 로그의 `ip:` 값을 확인해 `WRITEABLE_IP` 를 맞추세요. 리눅스 호스트에서는 `--network host` 로 실행하면 실제 IP 가 그대로 보입니다. (이때 `-p` 는 필요 없음)
- `plc.ini` 는 이미지에 포함됩니다. 재빌드 없이 바꾸려면 `-v ${PWD}/plc.ini:/app/plc.ini` 로 마운트하고 컨테이너를 재시작합니다.

---

## 5. plc.ini

PLC 별 섹션에 읽기 대상 영역(RANGE)을 정의합니다. 스케줄이 모든 RANGE 를 주기적으로 읽어 캐싱합니다.
UTF-8 로 저장하세요.

```ini
[PLC01]
PLCTYPE=MITSUBISHI
IP=192.168.0.121
PORT=1025
DESCRIPTION=barcode CTS
TAG=CTS_BCD                 ; ← 요청의 PLCALIAS 로 사용
PLCGROUP=BARCODE
RANGE00=READ_FLAG,D510,1,0  ; RANGEALIAS,ADDRESS,LENGTH,POS
RANGE01=DATA_BODY,D1000,33,0
```

| 항목 | 설명 |
|---|---|
| `TAG` | PLC 별칭. 요청 바디의 `PLCALIAS` 와 일치해야 합니다. **TAG 가 없는 섹션은 무시됩니다.** |
| `RANGEnn` | `RANGEALIAS,ADDRESS,LENGTH,POS` 순서. 번호순으로 요청합니다. |
| RANGEALIAS 가 `RANGEALIAS` 옵션에 포함 | 변경 이력 큐(서브 캐싱) 대상 (기본 `READ_FLAG`) |

- `;`, `#` 로 시작하는 줄과 값 뒤 ` ;` 이후는 주석으로 처리됩니다.
- 수정 후에는 이미지를 다시 빌드하거나(포함 방식), 컨테이너를 재시작해야(마운트 방식, `docker restart plc_rest_gateway`) 반영됩니다.

---

## 6. API

모든 요청은 `RES_SERVER`(기본 `http://<서버IP>:8123` 또는 `:8129`) 로 보냅니다. URI 경로는 구분하지 않으며 바디의 `COMMAND` 로 분기합니다.

지원 Content-Type: `application/json`, `application/x-www-form-urlencoded` (GET 쿼리스트링도 파싱)

### 6.1 READ

| 파라미터 | 필수 | 설명 |
|---|---|---|
| `COMMAND` | O | `READ` |
| `PLCALIAS` | O | plc.ini 의 `TAG` |
| `RANGEALIAS` | O | plc.ini RANGE 의 별칭 |
| `POS` | O | plc.ini RANGE 의 POS 와 **같은 문자열** |
| `LENGTH` | O | plc.ini RANGE 의 LENGTH 와 **같은 문자열** |

```powershell
curl.exe -X POST http://localhost:8123/ -H "Content-Type: application/x-www-form-urlencoded" -d "COMMAND=READ&PLCALIAS=CTS_BCD&RANGEALIAS=DATA_BODY&POS=0&LENGTH=33"
```

응답 처리 방식

| 조건 | 응답 |
|---|---|
| 캐시 없음 (plc.ini 에 없는 영역, 값 불일치) | PLC 게이트웨이로 직접 요청한 결과 |
| 캐시 갱신 후 1500ms 초과 | PLC 게이트웨이로 직접 요청한 결과 (모든 경우) |
| `RANGEALIAS` 옵션 대상 + WRITE 비허용 IP | 1200ms 이내 변경 이력(큐)이 있으면 그 값, 없으면 캐시 값 |
| 그 외, 캐시 갱신 후 1000ms 이내 | 캐시 값 |
| 그 외, 캐시 갱신 후 1000ms 초과 | PLC 게이트웨이로 직접 요청한 결과 |

> 캐시 키는 `PLCALIAS + RANGEALIAS + POS + LENGTH` 입니다. 하나라도 plc.ini 와 다르면 캐시를 쓰지 못하고 매번 PLC 로 직접 요청합니다.
> 로그에 `direct send` 만 찍힌다면 요청 값을 확인하세요.

### 6.2 WRITE

```powershell
curl.exe -X POST http://localhost:8123/ -H "Content-Type: application/x-www-form-urlencoded" -d "COMMAND=WRITE&PLCALIAS=CTS_BCD&RANGEALIAS=READ_FLAG&POS=0&LENGTH=1&DATA=..."
```

> `COMMAND=WRITE` 외의 파라미터(`DATA` 등)는 PLC 게이트웨이 규격을 따릅니다. 중계 서버는 요청을 그대로 전달합니다.

| 클라이언트 IP | 동작 |
|---|---|
| `WRITEABLE_IP` 에 포함 | PLC 게이트웨이로 그대로 전달, 결과 응답 |
| 그 외 | PLC 로 보내지 않고 `200 [DONE]` 만 응답 |

### 6.3 그 외 COMMAND

`READ`/`WRITE` 가 아닌 요청(상태 조회 등)은 PLC 게이트웨이로 그대로 전달합니다.

### 6.4 오류

처리 중 예외가 발생하면 `400` 과 예외 메시지를 응답합니다.
