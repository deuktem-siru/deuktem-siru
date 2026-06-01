# 기술 구조 — 득템시루

[요구사항](../features/requirements.md)을 구현하는 아키텍처·소스 구조와 남은 작업을 다룬다(검증: [검증 기준](../development/verification.md), 결정 기록: [설계 결정](../decisions/README.md), 실행: [프로젝트 구성](../../README.md#프로젝트-구성)).

## 아키텍처와 경계

```mermaid
flowchart LR
    B[구매자 앱] --> API[Spring Boot API]
    S[판매자 앱] --> API
    API --> DB[(PostgreSQL)]
    API --> IMG[상품 이미지 저장소]
    API --> K[Kakao 로그인]
    API -.-> F[FCM 알림]
```

API·DB·앱 ID·저장소 키를 유지하며 백엔드(`com.deuktemsiru`)는 모듈러 모놀리스, Android는 MVVM·클린 아키텍처로 패키지를 분리한다.

### 주문 계산 코어

[공유 Kotlin 모듈](../../shared/src/main/kotlin/com/deuktemsiru/core/CommerceCore.kt)(`com.deuktemsiru:core`, Java 11 타깃 JVM 라이브러리)는 픽업 시간, 할인가·할인율, 주문 상태 전이, 3% 정산 수수료 반올림을 계산한다. 백엔드와 Android `common` 모듈이 Gradle Composite Build(`includeBuild("../shared")`)로 동일한 바이트코드를 공유한다. 서버가 권한, 재고 잠금, 취소·환불, 픽업 통계, 정산 확정을 담당하며 앱은 저장된 정산 금액을 재계산하지 않는다.

### 백엔드 경계

[백엔드](../../backend/src/main/kotlin/com/deuktemsiru/modules)는 Spring Boot JAR 하나와 PostgreSQL 하나를 사용한다. 각 모듈은 자신의 엔티티와 저장소를 관리한다. 다른 모듈은 `api` 패키지의 계약을 통해서만 접근한다. 아래 표는 Kotlin 코드에서 직접 참조할 수 있는 모듈을 정리한 것이다.

| 모듈 | 책임 | 참조 허용 모듈 |
| --- | --- | --- |
| `identity` | 카카오 로그인, JWT, 회원, 시루 잔액, 픽업 통계 | 없음 |
| `store` | 판매자 매장, 사업자 정보, 승인, 소유권, 매장 평점 저장 | `identity` |
| `catalog` | 메뉴, 상품, 재고, 매장·상품 탐색과 찜 | `identity`, `store` |
| `cart` | 장바구니 수량과 동일 매장 검사 | `identity`, `catalog` |
| `order` | 주문, 픽업, 결제·환불 기록, 시루 차감·환급 요청, 매출 집계 | `identity`, `store`, `catalog` |
| `review` | 리뷰 작성 자격, 삭제, 평점 재집계 | `identity`, `store`, `order` |
| `settlement` | 월 정산, 출금 신청, 지급·반려 | `identity`, `store`, `order` |
| `notification` | 인박스, 판매자 알림, 수신자 중복 제거, FCM | `identity`, `store`, `catalog`, `order` |

각 모듈 안에서 HTTP 어댑터(`adapter/inbound/web`)는 서비스(`application/service`)를 호출한다. 서비스는 도메인과 `adapter/out/persistence`의 Spring Data `JpaRepository`를 직접 사용한다. 공통 페이징·오류·이미지 저장은 `common`, 보안·관측성 조립과 비운영 시드 생성은 `configuration`에 둔다.

**데이터 접근**. 모듈 간 연관관계는 엔티티에 표준 `@ManyToOne(fetch = FetchType.LAZY)`·`@JoinColumn`으로 선언한다. 이 참조는 트랜잭션 안에서 사용하며 외부 응답으로 내보낼 때 DTO로 변환한다. 판매자 홈에 필요한 판매 상품 수와 대기 주문 수는 `store`가 정의한 조회 인터페이스를 `catalog`와 `order`가 각각 구현해 제공한다.

**주문과 취소**. 주문 시 회원을 잠근 뒤 상품 ID 오름차순으로 재고를 잠근다. `catalog`가 재고를 차감하고 `payment`가 결제 기록을 저장한다. 시루 잔액은 `identity`가 변경한다. 주문과 결제는 같은 트랜잭션에서 처리하므로 결제 실패 시 주문과 재고 변경도 함께 취소된다. 주문 취소 시 환불과 재고 복원도 같은 트랜잭션에서 처리한다.

**동기 이벤트**. 상품 삭제 전 `ProductDeleting`을 받은 주문 모듈이 진행 중인 주문을 확인하고 필요하면 삭제를 중단한다. 로그아웃 시 `MemberLoggedOut`을 받은 알림 모듈이 회원의 FCM 토큰을 비활성화한다. 두 처리 모두 발행자의 트랜잭션에 참여한다. [경계와 트랜잭션 검증](../development/verification.md#아키텍처-경계-및-api-계약-검증)에서 검사 범위를 확인할 수 있다.

### Android 경계

| 패키지 | 책임 |
| --- | --- |
| `domain` | 도메인 모델(Gson `@SerializedName` 별칭 포함)·결제/가격/판매 규칙 |
| `data` | Retrofit·OkHttp(`RetrofitClient.api`), 저장소·세션 구현 |
| `presentation/{navigation,view,viewmodel,widget}` | Jetpack Compose 화면·차트·Navigation Compose 경로, `RetrofitClient.api` 직접 호출 및 상태가 있는 ViewModel(구매자 `HomeViewModel`·`PaymentViewModel`, 판매자 `SalesViewModel`·`SettlementViewModel`) |
| 루트 `AppGraph` | 상태가 있는 ViewModel과 저장소 조립 |

## 소스 구조

- **공유 모듈**(`shared/`, 순수 Kotlin/JVM·Java 11 타깃): 할인·상태 전이·정산 수수료·픽업 슬롯 정책과 JUnit 5 단위 테스트를 제공한다.
- **백엔드**(`backend/`, Kotlin 2.2·JDK 21 Virtual Threads·Spring Boot 4.2.1·JPA·PostgreSQL 18.7): Flyway B5·V1~V6, Actuator·OpenTelemetry(W3C `traceparent` 전파 및 `OTEL_EXPORTER_OTLP_ENDPOINT` 기반 옵트인 OTLP → OpenObserve)를 사용하며 FCM은 `APP_FCM_ENABLED=true`로 활성화한다.
- **Android**(`android-app/`, minSdk 29, Jetpack Compose + Material 3 + Navigation Compose): 구매자 `buyer`(단일 `MainActivity`·Google Maps `AndroidView`·ZXing QR), 판매자 `seller`(단일 `MainActivity`·Compose Canvas 차트·ZXing 스캐너 `AndroidView`·mock 유지), 공통 라이브러리 `common`(Material 3 테마·플로팅 내비게이션·인증·카카오·암호화 저장소·푸시)으로 구성한다.
- **계약·변경**: [데이터 모델](data-model.md)과 [배포 가이드](../operations/deploy.md)를 따른다. API 변경 시 백엔드, 두 앱(`ApiService.kt`·`ApiModels.kt`·`common`), 그리고 [OpenAPI 스냅샷](../api/openapi.json)을 함께 갱신한다.

## REST API 계약

요청·응답 규칙과 자동 생성된 OpenAPI 명세는 [REST API 계약](../api/README.md)에서 확인한다.

## 남은 작업과 리스크

| 단계 / 항목 | 계획·현재 제약 | 재개 조건·확인할 내용 |
| --- | --- | --- |
| P0 안전장치 | 결제 통합 검사·prod 설정·OpenAPI 계약 회귀 고정 | CI 상시 통과 유지 |
| P1 이미지 | 로컬 또는 비공개 S3, 동일한 백엔드 URL | 기존 파일 이관과 인스턴스 교체 후 조회 검증 |
| P1 배포·릴리스 | [수동 배포](../operations/deploy.md#수동-배포) 및 두 앱 릴리스 구성 | HTTPS·서명·Kakao·FCM 설정 및 실기기 점검 |
| 운영 DB 초기화 | B5로 빈 DB 초기화 | [배포 전 DB 준비](../operations/deploy.md#배포-전-db-준비)에 따라 초기 스키마 구성 |
| 정산·인증·시크릿·부하·P2 | 수기 송금, 단일 `APP_ADMIN_TOKEN`, 환경 파일 시크릿, k6 기준 미정, 폴링·신고·차트 개선 | 운영 정책·목표 부하 확정 후 P1 이후 반영 |
