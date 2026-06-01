# Android 디자인 기준 — 득템시루

[문서 목차](../README.md)

Opaque Liquid / Soft Relief 스타일의 Jetpack Compose · Material 3 디자인 기준이다([Theme.kt](../../android-app/common/src/main/java/com/deuktemsiru/common/ui/Theme.kt), [Components.kt](../../android-app/common/src/main/java/com/deuktemsiru/common/ui/Components.kt)).

- 표면·깊이: 불투명 배경 `#FAF6F0`, 카드 `#FFFFFF`(블러·투과·전체 alpha 축소 없음; 구매자 다크 테마도 불투명 전환). 미묘한 경계선(`#EFE5D9`)과 부드러운 elevation(`1dp`)으로 표면을 구분한다.
- 형태·간격·텍스트: 카드 `28dp`, 입력·주요 버튼 `18dp`, 중간 컴포넌트 `20dp`, 탐색 필(pill) 형태. `4dp` 기준, 화면 여백 `20dp`, 섹션 간격 `16~24dp`. 앱에 포함한 나눔스퀘어 네오(NanumSquare Neo)(본문 `#191F28`, 보조 `#333D4B`, 설명 `#596579`). 기존 ripple·disabled·loading을 유지한다.
- 브랜드 팔레트(`DeuktemsiruTheme` / `SiruPalette`): 원색 `brandOrange` `#ED6C00`(런처 아이콘 공통, 흰 글자 대비 3.11:1이라 작은 글자 면 제외), UI 기본 `primary`/`primaryFixed` `#B64E00`(대비 5.15:1, 주요 버튼·배지·차트·강조 텍스트), `primaryLight` `#FFF0E3`(글자 `#351500`), `primaryDark` `#843B00`. 구매자 다크 모드는 강조 `#FFB77D`(글자 `#4D2200`), 컨테이너 `#843B00`(글자 `#FFF0E3`), 고정 브랜드 면 `#B64E00`. 시루 그린(`#16704A`) 및 성공/경고/오류 색상을 유지한다.

- 구매자 홈과 찜 목록에서 가격·재고는 카드 너비를 모두 쓰며 공간이 부족하면 줄을 바꾼다. 판매자 홈은 매출을 주황색 면에, 주문 상태를 같은 너비의 칸에 표시한다. 선택한 탭은 아이콘 뒤에 주황색 계열의 필을 표시한다.

## 탐색, 고정 작업 및 복구

- 하단 탐색·고정 작업 바: `SiruFloatingNavBar`(높이 `74~80dp`, 좌우 `16dp`, 하단 `12dp` + `navigationBarsPadding()`, 필 형태, 흰색→`#FFF9F2` 불투명 표면)와 `SiruFloatingActionBar`(패딩 `12dp`, elevation `8dp`)로 구성하며 목록 스크롤 콘텐츠는 바 뒤까지 확장된다.
- 우선순위·복구: 요약 카드와 작업 진입을 분리하고, 빈 목록·검색 없음·실패·로딩마다 다음 행동을 제공한다. 동사형 버튼 라벨을 일관되게 쓰고 오류 시 입력값을 보존하며 중복 저장을 막는다.

## 검증

[Android 빌드](../../android-app/README.md#시작하기)와 [테스트](../../android-app/README.md#테스트)로 컴파일·Debug APK·회귀 검사를 확인하고, 간격·대비·안전 영역은 에뮬레이터·기기에서 확인한다.
