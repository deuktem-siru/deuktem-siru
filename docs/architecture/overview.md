# 기술 구조 — 득템시루

[요구사항](../features/requirements.md)을 구현하는 아키텍처·소스 구조와 남은 작업을 다룬다(검증: [검증 기준](../development/verification.md), 결정 기록: [설계 결정](../decisions/README.md), 실행: [프로젝트 구성](../../README.md#프로젝트-구성)).

## 아키텍처와 경계

API·DB·앱 ID·저장소 키를 유지하며 백엔드(`com.deuktemsiru`)는 헥사고날, Android는 MVVM·클린 아키텍처로 패키지를 분리한다.

### 주문 계산 코어

[공유 Kotlin 코어](../../core/src/main/kotlin/com/deuktemsiru/core/CommerceCore.kt)(`com.deuktemsiru:core`, Java 11 타깃 JVM 라이브러리)는 픽업 시간, 할인가·할인율, 주문 상태 전이, 3% 정산 수수료 반올림을 계산한다. 백엔드와 Android `common` 모듈이 Gradle Composite Build(`includeBuild("../core")`)로 동일한 바이트코드를 공유한다. 서버가 권한, 재고 잠금, 취소·환불, 픽업 통계, 정산 확정을 담당하며 앱은 저장된 정산 금액을 재계산하지 않는다.

### 백엔드 경계

| 패키지 | 책임 |
| --- | --- |
| `domain` | 업무 모델·상태, JPA 매핑 |
| `application` | `service`·`dto`, `port/out`(`EntityStore`, `PageQuery`, `IntegrationPorts.kt`의 `IdentityProvider`·`TokenIssuer`·`ImageStorage`·`PushSender`) |
| `adapter/inbound/web` | HTTP 입력 검증·변환, 서비스 직접 호출 |
| `adapter/out/{persistence,...}` | Spring Data JPA·페이지 변환 및 인증·이미지·푸시 외부 연동 |
| `configuration`, `common` | 빈 조립·시드, 가상 스레드·OTel 트레이싱 전파·옵트인 OTLP 설정, 오류 처리 등 공통 지원 |

의존성은 `web → application → domain`, `adapter/out → application/port/out`이다. 포트에 Spring Data 타입을 노출하지 않으며 `domain`·`application`은 OpenTelemetry·Micrometer·Spring Web에 의존하지 않는다.

### Android 경계

| 패키지 | 책임 |
| --- | --- |
| `domain/{model,repository}` | 도메인 모델(Gson·Android·Compose 무의존)·결제/가격/판매 규칙, suspend 저장소 계약 |
| `data` | Retrofit·OkHttp, `WireJson.kt`·별칭 어댑터, 저장소·업로드·세션 구현 |
| `presentation/{navigation,view,viewmodel,widget}` | Jetpack Compose 화면·차트·Navigation Compose 경로, `AppViewModel`·StateFlow 상태 조정(구매자 `Home`·`Store`·`Cart`·`PaymentViewModel`, 판매자 `SalesViewModel`) |
| 루트 `AppGraph` | 앱별 저장소 주입과 ViewModel factory 조립 |

의존성은 `Compose Screen → ViewModel → domain`, `data → domain`이다. ViewModel은 View·Context·Compose UI 타입을 보관하지 않고 Kotlin 인터페이스 위임으로 저장소를 호출한다.

## 소스 구조

- **공유 코어**(`core/`, 순수 Kotlin/JVM·Java 11 타깃): 할인·상태 전이·정산 수수료·픽업 슬롯 정책과 JUnit 5 단위 테스트를 제공한다.
- **백엔드**(`backend/`, Kotlin 2.2·JDK 21 Virtual Threads·Spring Boot 4.2.1·JPA·PostgreSQL 18.7): Flyway V1~V5, Actuator·Prometheus·Grafana·OpenTelemetry(W3C `traceparent` 전파 및 `OTEL_EXPORTER_OTLP_ENDPOINT` 기반 옵트인 OTLP)를 사용하며 FCM은 `APP_FCM_ENABLED=true`로 활성화한다.
- **Android**(`android-app/`, minSdk 29, Jetpack Compose + Material 3 + Navigation Compose): 구매자 `buyer`(단일 `MainActivity`·Google Maps `AndroidView`·ZXing QR), 판매자 `seller`(단일 `MainActivity`·Compose Canvas 차트·ZXing 스캐너 `AndroidView`·mock 유지), 공통 라이브러리 `common`(Material 3 테마·플로팅 내비게이션·인증·카카오·암호화 저장소·푸시)으로 구성한다.
- **계약·변경**: [데이터 모델](data-model.md)과 [배포 가이드](../operations/deploy.md)를 따른다. API 변경 시 백엔드, 두 앱(`ApiService.kt`·`ApiModels.kt`·`common`), 그리고 [OpenAPI 스냅샷](../api/openapi.json)을 함께 갱신한다.

## REST API 계약

요청·응답 규칙과 자동 생성된 OpenAPI 명세는 [REST API 계약](../api/README.md)에서 확인한다.

## 남은 작업과 리스크

| 단계 / 항목 | 계획·현재 제약 | 재개 조건·확인할 내용 |
| --- | --- | --- |
| P0 안전장치 | 결제 통합 검사·prod 설정·OpenAPI 계약 회귀 고정 | CI 상시 통과 유지 |
| P1 이미지 (로컬 `uploads/menu-images`) | `ImageStorage.save`(`MenuImageStorageService`)를 S3+CloudFront(OAC, IAM `s3:PutObject/GetObject/DeleteObject`)로 교체(dev는 로컬 유지) | `aws s3 sync` 이관, DB `/uploads/...` URL 치환, 인스턴스 교체 후 조회 검증 |
| P1 배포·릴리스 | [수동 배포](../operations/deploy.md#수동-배포) 및 두 앱 릴리스 구성 | HTTPS·서명·Kakao·FCM 설정 및 실기기 점검 |
| 운영 DB 초기화 | V1~V5에 초기 테이블 생성 SQL이 없음 | [배포 전 DB 준비](../operations/deploy.md#배포-전-db-준비)에 따라 초기 스키마 구성 |
| 정산·인증·시크릿·부하·P2 | 수기 송금, 단일 `APP_ADMIN_TOKEN`, 환경 파일 시크릿, k6 기준 미정, 폴링·신고·차트 개선 | 운영 정책·목표 부하 확정 후 P1 이후 반영 |
