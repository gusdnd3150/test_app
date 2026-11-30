# WorkHelper

WorkHelper는 Java 8과 Spring Boot 2.7.18 기반의 테스트 프로그램입니다.

## 빌드 및 실행

`JAVA_HOME`을 JDK 8로 설정한 뒤 Maven 3.5 이상에서 실행합니다.

```powershell
mvn -version
mvn clean package
& "$env:JAVA_HOME/bin/java.exe" -jar target/workhelper.jar
```

`package`는 `src/main/proto`에서 Protobuf 메시지와 gRPC 스텁을 생성하고 기존 테스트를 실행합니다. Tibero 프로필에는 저장소의 `lib/tibero6-jdbc-14.jar`를 사용하며, 이 드라이버는 실행 JAR에도 포함됩니다.

애플리케이션 실행에는 선택한 Spring 프로필의 데이터베이스 및 소켓 설정이 사용됩니다. 프로필을 변경하려면 실행 명령 뒤에 `--spring.profiles.active=프로필명`을 전달합니다.

로그 경로를 바꾸려면 `WORKHELPER_LOG_HOME` 환경 변수를 설정합니다. 기본 경로는 `D:/logs/app`입니다.
