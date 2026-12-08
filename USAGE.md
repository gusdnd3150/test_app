# PLC 중계 미들웨어 사용 가이드

클라이언트의 PLC 읽기/쓰기 HTTP 요청을 받아 PLC 게이트웨이로 전달하는 중계 서버입니다.
주기적으로 PLC 값을 읽어 캐싱해 두고, 읽기 요청에는 캐시 값을 우선 응답하여 PLC 부하를 줄입니다.

- Java 8 / Spring Boot 2.7.18 / Netty (웹 서버 없이 `WebApplicationType.NONE` 으로 기동)
- 소켓·스케줄 설정은 DB(H2 또는 SQLite) 테이블에, PLC 읽기 대상은 `plc.ini` 에 정의

---

## 1. 동작 구조

```
 클라이언트 ──HTTP──▶ [RES_SERVER :8123] ──▶ requestClient
                                               ├─ COMMAND=READ  → 캐시 응답 or PLC 직접 요청
                                               ├─ COMMAND=WRITE → 허용 IP만 PLC 로 전달, 그 외는 [DONE] 응답
                                               └─ 그 외         → PLC 로 그대로 전달

 스케줄(500ms) ──▶ schPlcRequest ──▶ [REQ_CLIENT → PLC 게이트웨이] ──응답──▶ requestServerResponse
                     plc.ini 의 RANGE 전부 READ 요청                          ├─ mainCaching (최신값 캐시)
                                                                              └─ subCaching  (READ_FLAG 변경 이력 큐)
```

| 구분 | 설명 |
|---|---|
| RES_SERVER | 클라이언트 요청을 받는 HTTP 서버 소켓 (기본 `0.0.0.0:8123`) |
| REQ_CLIENT | 스케줄 읽기 요청을 PLC 게이트웨이로 보내는 HTTP 클라이언트 소켓 (기본 `127.0.0.1:5000`) |
| plc.request.ip/port | 캐시를 쓰지 않는 요청(직접 전달, WRITE 등)을 보낼 PLC 게이트웨이 주소 |

> 소켓 IP/포트, 스케줄 주기는 DB 테이블(`TB_SK_PKG_SK_DT`, `TB_SK_PKG_SCH`)에서 관리합니다. ([6장](#6-db-설정-소켓스케줄) 참고)
> 게이트웨이 주소를 바꿀 때는 `PLC_IP/PLC_PORT` 와 `TB_SK_PKG_SK_DT` 의 `REQ_CLIENT` 를 **함께** 바꿔야 합니다.

---

## 2. 배포 폴더 구성

모든 상대 경로는 **실행 경로(작업 디렉터리)** 기준입니다.

```
C:\app\
 ├─ rest_middleware.jar     # 빌드 결과 target\workhelper.jar 를 복사/이름 변경
 ├─ run.bat                 # 실행 스크립트
 ├─ plc.ini                 # PLC 읽기 대상 정의 (필수, 없으면 기동 실패)
 ├─ core.db                 # (선택) H2 최초 생성 시 데이터를 가져올 SQLite DB
 ├─ core_h2.mv.db           # H2 DB 파일 (최초 기동 시 자동 생성)
 └─ log\                    # 로그 (자동 생성)
```

---

## 3. 빌드

JDK 8 + Maven 3.5 이상

```powershell
mvn clean package
```

결과물: `target\workhelper.jar`

---

## 4. 실행

### 4.1 run.bat

```bat
@echo off
cd /d %~dp0

java ^
 -Xms512m -Xmx512m ^
 -XX:MaxDirectMemorySize=256m ^
 -XX:+HeapDumpOnOutOfMemoryError ^
 -XX:HeapDumpPath=.\log ^
 -Dspring.profiles.active=h2 ^
 -DH2_PORT=3000 ^
 "-DWRITEABLE_IP=127.0.0.1,10.166.134.238" ^
 -DPLC_IP=127.0.0.1 ^
 -DPLC_PORT=5000 ^
 -jar rest_middleware.jar

pause
```

주의 사항
- 줄 연결은 `^` 를 사용하며, **`^` 뒤에 공백이 있으면 안 됩니다.** (`\` 는 bash 문법이라 동작하지 않음)
- `-D` 옵션은 반드시 `-jar` **앞**에 둡니다.
- `cd /d %~dp0` 는 bat 위치를 실행 경로로 고정합니다. plc.ini / DB / 로그가 모두 실행 경로 기준이므로 지우지 마세요.
- 쉼표가 들어가는 값(`WRITEABLE_IP`)은 따옴표로 감쌉니다.

### 4.2 실행 옵션

| 옵션 | 프로퍼티 | 기본값 | 설명 |
|---|---|---|---|
| `-Dspring.profiles.active` | | `h2` | 사용할 프로필 (`h2`, `dev`, `local`) |
| `-DPLC_IP` | `plc.request.ip` | `127.0.0.1` | PLC 게이트웨이 IP (직접 전달용) |
| `-DPLC_PORT` | `plc.request.port` | `5000` | PLC 게이트웨이 포트 |
| `-DWRITEABLE_IP` | `plc.write.accept.ip` | `127.0.0.1,...` | WRITE 를 실제로 PLC 에 전달할 클라이언트 IP 목록 (쉼표 구분) |
| `-DH2_PORT` | `sk.h2.console.port` | `3000` | H2 웹 콘솔 포트 (h2 프로필) |
| `-DSK_URL` | `sk.datasource.url` | `jdbc:h2:file:./core_h2;AUTO_SERVER=TRUE` | DB 접속 URL |
| `-DSK_H2_IMPORT_SQLITE` | `sk.h2.import-sqlite` | `core.db` | H2 최초 생성 시 데이터를 복사할 SQLite 파일 (빈 값이면 복사 안 함) |

> 같은 PC 에서 `localhost` 로 접속하면 클라이언트 IP 가 `0:0:0:0:0:0:0:1` 로 들어올 수 있습니다.
> 로컬 테스트 시 `WRITEABLE_IP` 에 함께 넣거나 `127.0.0.1` 로 접속하세요.

### 4.3 프로필

| 프로필 | DB | 비고 |
|---|---|---|
| `h2` (기본) | H2 파일 DB `./core_h2` | 웹 콘솔 제공, 최초 1회 `core.db` 데이터 자동 복사 |
| `dev`, `local` | SQLite `core.db` | |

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
| `RANGEALIAS = READ_FLAG` | 변경 이력 큐(서브 캐싱) 대상 플래그 |

- `;`, `#` 로 시작하는 줄과 값 뒤 ` ;` 이후는 주석으로 처리됩니다.
- 수정 후에는 **재기동**해야 반영됩니다.

---

## 6. DB 설정 (소켓/스케줄)

| 테이블 | 주요 값 | 설명 |
|---|---|---|
| `TB_SK_PKG_SK_MST` | `RES_SERVER`(SERVER/HTTP), `REQ_CLIENT`(CLIENT/HTTP) | 소켓 그룹 정의 |
| `TB_SK_PKG_SK_DT` | `RES_SERVER 0.0.0.0:8123`, `REQ_CLIENT 127.0.0.1:5000` | 소켓 IP/포트 |
| `TB_SK_PKG_SCH` | `MSEC / 500 / schPlcRequest` | PLC 읽기 스케줄 주기(ms) |
| `TB_SK_PKG_SK_IN` | `RES_SERVER → requestClient`, `REQ_CLIENT → requestServerResponse` | 수신 메시지 → 처리 메서드 매핑 |

### H2 웹 콘솔 (h2 프로필)

1. 브라우저에서 `http://localhost:3000` (또는 `H2_PORT`) 접속
2. 로그인 정보
   - JDBC URL: `jdbc:h2:file:<실행 경로>/core_h2;AUTO_SERVER=TRUE`
     예) `jdbc:h2:file:C:/app/core_h2;AUTO_SERVER=TRUE`
   - User Name: `sa` / Password: (빈 값)
3. `AUTO_SERVER=TRUE` 이므로 앱 실행 중에도 접속 가능합니다.

> 콘솔은 localhost 에서만 접속됩니다. 포트가 사용 중이면 경고 로그만 남기고 앱은 정상 기동합니다.
> DB 를 처음부터 다시 만들려면 앱 종료 후 `core_h2.mv.db` 를 삭제하고 재기동합니다. (이때 `core.db` 데이터가 다시 복사됨)

---

## 7. API

모든 요청은 `RES_SERVER`(기본 `http://<서버IP>:8123`) 로 보냅니다. URI 경로는 구분하지 않으며 바디의 `COMMAND` 로 분기합니다.

지원 Content-Type: `application/json`, `application/x-www-form-urlencoded` (GET 쿼리스트링도 파싱)

### 7.1 READ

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
| 캐시 갱신 후 1000ms 이내 | 캐시 값 |
| 캐시 갱신 후 1000ms 초과 | PLC 게이트웨이로 직접 요청한 결과 |
| `READ_FLAG` + WRITE 비허용 IP | 1200ms 이내 변경 이력(큐)이 있으면 그 값, 없으면 캐시 값 |

> 캐시 키는 `PLCALIAS + RANGEALIAS + POS + LENGTH` 입니다. 하나라도 plc.ini 와 다르면 캐시를 쓰지 못하고 매번 PLC 로 직접 요청합니다.
> 로그에 `direct send` 만 찍힌다면 요청 값을 확인하세요.

### 7.2 WRITE

```powershell
curl.exe -X POST http://localhost:8123/ -H "Content-Type: application/x-www-form-urlencoded" -d "COMMAND=WRITE&PLCALIAS=CTS_BCD&RANGEALIAS=READ_FLAG&POS=0&LENGTH=1&DATA=..."
```

> `COMMAND=WRITE` 외의 파라미터(`DATA` 등)는 PLC 게이트웨이 규격을 따릅니다. 중계 서버는 요청을 그대로 전달합니다.

| 클라이언트 IP | 동작 |
|---|---|
| `WRITEABLE_IP` 에 포함 | PLC 게이트웨이로 그대로 전달, 결과 응답 |
| 그 외 | PLC 로 보내지 않고 `200 [DONE]` 만 응답 |

### 7.3 그 외 COMMAND

`READ`/`WRITE` 가 아닌 요청(상태 조회 등)은 PLC 게이트웨이로 그대로 전달합니다.

### 7.4 오류

처리 중 예외가 발생하면 `400` 과 예외 메시지를 응답합니다.

---

## 8. 로그

| 파일 | 내용 |
|---|---|
| `log/plc_test.log` | 시스템 로그 (요청/응답 상세, 캐시 처리 결과) |
| `log/plc_test_packet.log` | 패킷 로그 |
| `log/old/` | 일자별 롤링 파일, 30일 보관 |

주요 로그 키워드

| 키워드 | 의미 |
|---|---|
| `logicRead caching send` | 캐시 값으로 응답 |
| `logicRead direct send` | PLC 로 직접 요청 |
| `logicRead queue send` | READ_FLAG 변경 이력으로 응답 |
| `subCaching flag changed` | READ_FLAG 값 변경 감지 |
| `logicWrite accept direct send` / `virtual send` | WRITE 허용 / 가상 응답 |
| `[H2] web console started` | H2 콘솔 기동 |

---

## 9. 문제 해결

| 증상 | 원인 / 조치 |
|---|---|
| 기동 시 `INI 파일 없음` | 실행 경로에 `plc.ini` 가 없음. bat 의 `cd /d %~dp0` 확인 |
| bat 실행 시 옵션이 명령으로 인식됨 | `^` 뒤 공백 제거 |
| WRITE 가 항상 `[DONE]` | 클라이언트 IP 가 `WRITEABLE_IP` 에 없음 (로그의 `ip:` 확인, IPv6 `0:0:0:0:0:0:0:1` 주의) |
| READ 가 항상 `direct send` | 요청의 PLCALIAS/RANGEALIAS/POS/LENGTH 가 plc.ini 와 다름, 또는 스케줄 응답이 1초 이상 지연 |
| H2 콘솔 접속 안 됨 | 포트 충돌(로그 `web console not started` 확인) → `-DH2_PORT` 변경 |
| H2 콘솔에서 테이블이 안 보임 | JDBC URL 의 경로가 실제 `core_h2.mv.db` 위치와 다름 (확장자 `.mv.db` 는 빼고 입력) |
| 메모리 계속 증가 / OOM | `log\*.hprof` 힙 덤프 분석, `jstat -gcutil <PID> 1000` 으로 GC 확인 |
