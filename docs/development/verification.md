# 검증 기준 — 득템시루

완료 기준: [요구사항](../features/requirements.md) · 구조·남은 작업: [기술 구조](../architecture/overview.md) · 실행: [서버·앱 README](../../README.md#프로젝트-구성)

## 검증 전략

- `mise run core`로 순수 Kotlin 공유 코어(`core/`)의 할인·상태 전이·정산 수수료·픽업 슬롯 경계값을 검사한다. 기기 연결 후 `android-app/`에서 `./gradlew :buyer:connectedDebugAndroidTest :seller:connectedDebugAndroidTest`로 두 앱의 공유 코어 실행을 확인한다.
- [백엔드 테스트](../../backend/README.md#테스트): 단위·MockMvc/H2·통합 테스트·Jacoco·미완성 Stub 검사. 가상 스레드와 W3C `traceparent`·옵트인 OTLP 안전성은 `ObservabilityTest`, OpenAPI 드리프트 및 앱 경로 대조는 `OpenApiContractTest`와 `mise run api-contract`로 검증한다. 결제는 `DeuktemsiruApplicationTests`와 `OrderPaymentIntegrationTest`(동시 주문 12건/재고 5개, Docker 없으면 스킵되므로 CI로 판정), prod 설정은 `ProdSafetyTest`(JWT 비밀값·가상 스레드·옵트인 OTLP·시드 제외)로 확인한다.
- [Android 테스트](../../android-app/README.md#테스트): `common`·`buyer`·`seller` 단위 테스트와 Compose 디버그 APK 빌드(`:buyer:assembleDebug :seller:assembleDebug`)를 검증한다.
- [Security CI](../../.github/workflows/security.yml)에서 CodeQL·Gitleaks·Trivy 검사를 실행한다. [Dependabot](../../.github/dependabot.yml)은 보안 업데이트 PR만 생성한다. GitHub 저장소에서 Dependabot 알림과 보안 업데이트를 활성화한다.
- 운영 배포와 실기기는 [완료 기준](../features/requirements.md#완료-기준)으로 확인한다.

## 아키텍처 경계 및 API 계약 검증

- 백엔드 `CleanArchitectureTest`(패키지·포트·트랜잭션 경계 및 `domain`/`application`의 OTel·Micrometer·Spring Web 참조 금지)와 두 앱의 `CleanArchitectureTest`(domain·ViewModel의 data·UI·Compose·통신 참조 및 presentation의 `RetrofitClient.api` 직접 호출 금지)를 단위 테스트와 함께 실행한다.
- API 변경 시 `mise run openapi-export`로 [OpenAPI 스냅샷](../api/openapi.json)을 갱신하고 `mise run api-contract` 및 [REST API 계약](../api/README.md)으로 정상·권한 거부·오류 응답을 대조한다.
