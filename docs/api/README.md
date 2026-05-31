# REST API 계약 — 득템시루

- **진입점·원본**: 기본 경로는 `/api/v1`이며 Scalar(`/docs`)와 OpenAPI(`/v3/api-docs`)는 [백엔드 README](../../backend/README.md#사용-방법)에 따라 접속한다. 결정적으로 내보낸 OpenAPI 스냅샷은 [openapi.json](openapi.json)에 관리하며, 상세 구현 원본은 [업무 모듈](../../backend/src/main/kotlin/com/deuktemsiru/modules)별 컨트롤러(`adapter/inbound/web`)와 DTO(`application/dto`, `application/service`), [보안 설정과 예외 처리기](../../backend/src/main/kotlin/com/deuktemsiru/configuration)다.
- **계약 동기화**: API 변경 후 루트에서 `mise run openapi-export`로 [openapi.json](openapi.json)을 갱신하고 `mise run api-contract`로 구매자·판매자 앱 `ApiService.kt`의 경로·HTTP 메서드 일치 여부를 검증한다.
- **인증·권한**: 인증 경로는 `POST /api/v1/auth/kakao/login`, `POST /api/v1/auth/refresh`(개발 전용 디버그 로그인 포함, 만료·로그아웃은 [회원과 권한](../features/requirements.md#회원과-권한))다. 일반 요청은 무세션 Bearer JWT(`SELLER` 판매자 업무, `CONSUMER` 장바구니·주문·찜 및 소유권 검사)를 쓰고, `/api/v1/admin/**`는 `X-Admin-Token`을 사용한다.
- **추적 헤더**: 서버는 W3C `traceparent` 헤더를 전파하고 응답 헤더에 현재 스팬 컨텍스트를 반영한다.
- `POST /api/v1/sellers/products`의 JSON과 multipart 요청은 기존 필수 `originalPrice`·`discountPrice`와 함께 선택 필드 `discountRate`(정수 1~99)를 받는다. 할인율을 보내면 서버가 [할인가 규칙](../features/requirements.md#탐색주문픽업)으로 검산하고 불일치 시 400을 반환한다. 직접 가격을 입력하거나 기존 앱에서 요청할 때는 생략한다.
- `POST /api/v1/orders`의 선택 필드 `requestId`는 결제 시도별 UUID다. 동일 내용으로 재전송하면 기존 주문의 현재 상태를 반환한다. 생략한 기존 클라이언트에는 중복 방지가 적용되지 않는다.
- **응답·오류**: JSON 응답은 `ApiResponse<T> = {code, message, data}`이며 HTTP 상태를 먼저 판정한다(찜 생성 HTTP 201의 본문 `code` 200, 인증 필터의 빈 본문 오류 주의).

[기술 구조](../architecture/overview.md) · [검증 기준](../development/verification.md)
