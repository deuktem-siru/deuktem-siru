# 득템시루 Backend

## 소개

마감 임박 할인 상품의 지역 픽업 서비스를 제공하는 구매자·판매자 Android 앱 공통 REST API 서버입니다.

[시작하기](#시작하기) · [사용 방법](#사용-방법) · [테스트](#테스트) · [관련 문서](#관련-문서)

## 기술 스택

Kotlin · Spring Boot 4(JDK 21 Virtual Threads · OpenTelemetry) · Spring Data JPA · Spring Security · PostgreSQL · Flyway · JWT · 순수 Kotlin 공유 모듈(`shared/`) ([build.gradle.kts](build.gradle.kts))

### 아키텍처

9개 업무 모듈을 하나의 Spring Boot JAR로 배포하는 모듈러 모놀리스입니다. 각 모듈은 헥사고날 구조를 따릅니다. [모듈별 책임과 의존 관계](../docs/architecture/overview.md#백엔드-경계)를 참고하세요.

## 시작하기

`backend/`에서 `mise install`을 실행합니다. [작업 목록](mise.toml)은 `mise tasks`로 확인하고 기본 검사는 `mise run check`로 실행합니다. 서버만 빌드할 때는 Android SDK가 필요 없습니다.

JDK 21(`JAVA_HOME`)과 Docker(또는 PostgreSQL 18.7)를 준비하고 `backend/`에서 실행합니다(개발 기본은 `create-drop`, 기존 컨테이너는 `docker start deuktemsiru-postgres`, Windows는 `.\gradlew`, 로컬 설정은 [application.properties](src/main/resources/application.properties)):

```bash
docker run --name deuktemsiru-postgres -p 5432:5432 -d \
  -e POSTGRES_DB=deuktemsiru -e POSTGRES_USER=deuktemsiru -e POSTGRES_PASSWORD=deuktemsiru \
  postgres:18.7
./gradlew bootRun --args='--spring.profiles.active=dev'
```

컨테이너로만 빌드할 경우 저장소 루트에서 `docker build -f backend/Dockerfile .`을 실행합니다. Compose는 상위 폴더의 순수 Kotlin `shared/` 모듈을 함께 빌드합니다.

[docker-compose.yml](docker-compose.yml)(백엔드 `prod`·PostgreSQL·OpenObserve `:5080`) 실행 시에는 기존 서버·DB를 먼저 종료하고, 빈 DB는 [배포 전 DB 준비](../docs/operations/deploy.md#배포-전-db-준비)와 [EC2 초기 셋업](../docs/operations/deploy.md#ec2-초기-셋업)을 따릅니다:

```bash
export POSTGRES_PASSWORD=deuktemsiru APP_JWT_SECRET="$(openssl rand -hex 32)" OPENOBSERVE_PASSWORD="$(openssl rand -hex 16)"
docker compose up -d
```

## 사용 방법

| 대상 | 주소 | 비고 |
| --- | --- | --- |
| 로컬 API / 에뮬레이터 | `http://localhost:8080` / `http://10.0.2.2:8080` | [현재 업무 규칙](../docs/features/requirements.md#현재-업무-규칙) 참고 |
| Scalar / OpenAPI | [Scalar](http://localhost:8080/docs) / [OpenAPI](http://localhost:8080/v3/api-docs) | 응답은 [API 계약](../docs/api/README.md)에 따라 HTTP 상태를 먼저 확인합니다. |

`prod`가 아니고 DB가 비어 있으면 [DataInitializer.kt](src/main/kotlin/com/deuktemsiru/configuration/DataInitializer.kt)가 구매자 1명과 시흥시 매장 5곳(오이도굽는집·배곧 로스터리·정왕시장 분식·은행동 찬찬도시락·목감 우리반찬) 시드를 생성합니다.

`dev` 서버에서 Scalar로 API를 호출하려면 `POST /api/v1/auth/debug/login`에 구매자는 `{"role":"CONSUMER"}`, 판매자는 `{"role":"SELLER","email":"bakery@test.com"}`을 보냅니다. 응답의 `data.accessToken` 값을 Scalar의 `bearerAuth`에 입력한 뒤 역할에 맞는 요청을 실행합니다.

분산 추적은 W3C `traceparent` 헤더를 기본 전파하며, OTLP 내보내기(OpenObserve)는 `OTEL_EXPORTER_OTLP_ENDPOINT` 환경변수를 설정한 경우에만 활성화됩니다(`OTEL_EXPORTER_OTLP_HEADERS`, `OTEL_METRICS_EXPORT_ENABLED`, `OTEL_LOGS_EXPORT_ENABLED` 지원).

## 테스트

Docker를 실행한 상태에서 검증합니다(Testcontainers 결제 통합 테스트 스킵 주의; `check`는 Jacoco·Stub·OpenAPI 드리프트 검사 포함):

```bash
./gradlew test check
./gradlew exportOpenApi
```

실행 중인 `dev` 서버에서 k6로 스모크·부하 테스트를 실행합니다. 스모크 테스트는 주문을 생성하고 취소합니다. macOS에서 Docker로 실행할 때는 `--network host` 대신 `-e BASE_URL=http://host.docker.internal:8080`을 사용합니다.

```bash
pnpm run k6:smoke
BASE_URL=http://localhost:8080 VUS=20 RAMP_UP=1m HOLD=3m RAMP_DOWN=30s pnpm run k6:load
docker run --rm -i --network host -v "$PWD:/work" -w /work grafana/k6 run tests/k6/smoke.js
```

## 관련 문서

- [프로젝트 문서](../README.md#관련-문서) · [배포 가이드](../docs/operations/deploy.md) · [Android 공통 안내](../android-app/README.md)
