# 득템시루

## 소개

득템시루는 근처 매장의 마감 임박 식품을 예약하고 매장에서 수령하는 서비스입니다.

[시작하기](#시작하기) · [사용 방법](#사용-방법) · [테스트](#테스트) · [관련 문서](#관련-문서)

### 핵심 기능

- 구매자는 지도에서 마감 할인 상품을 찾고 장바구니에 담아 모의 결제합니다.
- 판매자는 가격과 재고를 관리하고 주문을 승인합니다.
- 매장에서 구매자의 코드나 QR로 픽업을 확인한 뒤 판매자는 매출을 조회하고 정산을 신청합니다.

[상세 요구사항](docs/features/requirements.md)

### 주요 화면

[구매자 주문](assets/captures/buyer-payment.png) · [픽업 코드](assets/captures/buyer-pickup.png) · [판매자 주문 관리](assets/captures/seller-orders.png)

## 기술 스택

Android 앱은 Kotlin, Jetpack Compose(Material 3), Navigation Compose와 Retrofit을 사용합니다. 서버는 Kotlin, Spring Boot 4(가상 스레드·옵트인 OpenTelemetry), JPA와 PostgreSQL을 사용하며, 도메인 계산 규칙은 순수 Kotlin 공유 모듈(`shared/`)로 공유합니다.

### 아키텍처

구매자와 판매자 Android 앱은 공통 모듈과 하나의 Spring Boot API를 공유합니다. [기술 구조](docs/architecture/overview.md) · [데이터 모델](docs/architecture/data-model.md)

## 시작하기

### 사전 요구사항

JDK 21과 Android SDK 36.1(Build Tools 36.0.0)이 필요합니다. Gradle이 SDK를 찾도록 `ANDROID_HOME` 또는 `android-app/local.properties`의 `sdk.dir`을 설정합니다. 로컬 서버에는 Docker 또는 PostgreSQL 18.7이 필요합니다.

루트에서 `mise install`로 JDK와 uv를 설치합니다. 처음 실행할 때 신뢰 확인을 요청하면 [루트](mise.toml), [백엔드](backend/mise.toml), [Android](android-app/mise.toml) 설정을 검토한 뒤 해당 디렉터리에서 `mise trust`를 실행합니다.

### 설치 및 실행

공유 모듈, 서버, 앱은 Gradle Composite Build(`includeBuild("../shared")`)로 연결된 독립 Gradle 프로젝트입니다. Android Studio에서는 `android-app/`을 열고 서버 명령은 `backend/`에서 실행합니다.

1. [백엔드 실행 안내](backend/README.md#시작하기)에 따라 로컬 서버를 시작합니다.
2. [Android 설정과 빌드](android-app/README.md#시작하기)에 따라 서버 주소를 설정하고 두 앱을 실행합니다.

## 사용 방법

구매자 앱에서 상품을 선택해 주문하고 판매자 앱에서 승인합니다. 구매자 앱에서 픽업 코드를 확인한 뒤 판매자 앱에서 수령을 처리합니다. [업무 규칙](docs/features/requirements.md#현재-업무-규칙)

## 테스트

저장소 루트에서 `mise run check`를 실행하면 문서, OpenAPI 계약, 공통 Kotlin 모듈, 백엔드, Android 순서로 검사합니다. 각 검사만 실행하려면 `mise run docs`, `mise run api-contract`, `mise run shared`, `mise run backend`, `mise run android`를 사용합니다. `mise run openapi-export`는 `docs/api/openapi.json`을 갱신하고 `mise run build`는 서버 JAR와 디버그 APK를 만듭니다.

[백엔드 테스트](backend/README.md#테스트)와 [Android 테스트](android-app/README.md#테스트)를 개별 실행할 때는 각 디렉터리의 안내를 따릅니다. 실기기와 배포 환경의 검증 범위는 [검증 기준](docs/development/verification.md)에서 확인합니다.

## 관련 문서

<!-- doc-standard:start — check_docs.py --sync로 동기화한다. 이 구간은 직접 고치지 않는다. -->
[프로젝트 문서 목차](docs/README.md)에서 설계, 개발과 검증, 기능, API, 설계 결정, 운영 자료를 찾을 수 있다.
<!-- doc-standard:end -->

[작업 지침](AGENTS.md) · [요구사항](docs/features/requirements.md) · [API 계약](docs/api/README.md) · [배포](docs/operations/deploy.md) · [화면과 팀 구성](https://github.com/deuktem-siru/.github/blob/main/profile/README.md)

### 프로젝트 구성

| 경로 | 내용 |
| --- | --- |
| [shared/](shared/) | 픽업·할인·주문·정산 규칙을 구현한 순수 Kotlin/JVM 공유 라이브러리 |
| [backend/](backend/README.md) | Spring Boot 4 서버, 가상 스레드·OTel 트레이싱, DB 마이그레이션, API 테스트 |
| [android-app/](android-app/README.md) | Jetpack Compose 기반 구매자 `buyer`, 판매자 `seller`, 공통 UI·인증 모듈 `common` |
| [docs/](docs/README.md) | 요구사항, 설계, API 계약·OpenAPI 스냅샷, 설계 결정(ADR), 검증과 배포 절차 |
| [.github/workflows/](.github/workflows/) | Android, 백엔드, 문서, 보안(CodeQL·Gitleaks·Trivy) GitHub Actions |
