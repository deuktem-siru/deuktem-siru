# 데이터 모델 — 득템시루

[문서 목차](../README.md)

## 기준과 범위

컬럼·열거형 원본은 [업무 모듈별 JPA 엔티티](../../backend/src/main/kotlin/com/deuktemsiru/modules), [Flyway SQL](../../backend/src/main/resources/db/migration)(B5 초기 스키마 및 V1~V6 변경분), [운영 설정](../../backend/src/main/resources/application-prod.properties)(`ddl-auto=validate`·Flyway 활성; 개발은 `create-drop`·Flyway 비활성)이다. 빈 DB는 [배포 전 DB 준비](../operations/deploy.md#배포-전-db-준비)를 따른다.

## 관계도

JPA FK 기준이다(모두 독립 PK 비식별 관계 `..`; `notification.related_*_id`는 FK 없음, `payment.order_id`는 1:N, `business_info`는 `member`에만 연결).

```mermaid
erDiagram
    member ||..o{ business_info : member_id
    member ||..o{ cart_item : member_id
    product ||..o{ cart_item : product_id
    member ||..o{ fcm_token : member_id
    member ||..o| member_stats : member_id
    store ||..o{ menu_item : store_id
    member ||..o{ notification : member_id
    member ||..o{ orders : consumer_id
    store ||..o{ orders : store_id
    orders ||..o{ order_item : order_id
    product ||..o{ order_item : product_id
    orders ||..o{ payment : order_id
    store ||..o{ product : store_id
    menu_item o|..o{ product : menu_item_id
    product ||..o{ product_image : product_id
    member ||..o{ refresh_token : member_id
    member ||..o{ review : consumer_id
    store ||..o{ review : store_id
    orders ||..o{ review : order_id
    store ||..o{ settlement : store_id
    member ||..o{ store : owner_id
    store ||..o{ store_category : store_id
    store ||..o{ store_image : store_id
    member ||..o{ wishlist : member_id
    store ||..o{ wishlist : store_id
```

## 데이터 흐름과 저장 의미

- **메뉴·상품·주문:** `menu_item`은 상시 메뉴, `product`는 당일 판매 단위(메뉴 참조 선택, 이미지·매장 카테고리는 별도 테이블)다. `cart_item`은 재고 예약이 아니며 주문 생성 시 `orders`·`order_item`(`unit_price` 보존)을 만들고 재고를 차감한다(장바구니 자동 삭제 없음).
- **결제·정산·집계:** 주문 `request_id`는 구매자별로 유일하며 이전 앱은 NULL을 허용한다. 주문당 결제·환불(`REFUNDED`) 행이 여러 개 붙으며 시루(`member.siru_balance`)와 `external_transaction_id`는 내부 시뮬레이션이다. `settlement`는 `payment` FK 없이 기간별 정산을 기록한다([정산 기준](../features/requirements.md#매출과-알림)). 매장 평점·리뷰 수·회원 통계는 저장값이고 할인율·장바구니 합계는 계산값이다.
- **회원·인증·알림:** 탈퇴는 비활성화·시각 기록이며 `refresh_token`(폐기 여부)과 다중 기기 `fcm_token`을 둔다([회원과 권한](../features/requirements.md#회원과-권한)). `notification`의 `related_*_id`는 무FK 참조 ID다.

## 무결성과 삭제 경계

| 저장소 제약 | 의미 |
| --- | --- |
| `member_stats.member_id` UNIQUE | 회원별 통계 최대 1행 |
| `business_info.business_number`, `fcm_token.token`, `orders.pickup_code` UNIQUE | 사업자 번호·기기 토큰·픽업 코드 중복 방지 |
| `cart_item(member_id, product_id)`, `review(consumer_id, order_id)`, `wishlist(member_id, store_id)` UNIQUE | 장바구니 중복·주문별 중복 리뷰·매장 중복 찜 방지 |

회원 이메일·닉네임·소셜 ID와 매장 소유자 ID에는 DB UNIQUE가 없다. `Orders.items`, `Product.images`, `Store.categories/images/menuItems/products`의 `cascade=ALL`·`orphanRemoval=true`는 JPA 동작이며, 메뉴(비활성화)·상품(`DELETED`)·리뷰는 논리 삭제한다(UNIQUE 유지). 상태 전이·소유권은 [현재 업무 규칙](../features/requirements.md#현재-업무-규칙)을 따르며 스키마 변경 시 JPA 매핑과 새 Flyway SQL에 반영한다.

## 관련 문서

- [요구사항](../features/requirements.md) · [배포 가이드](../operations/deploy.md)
