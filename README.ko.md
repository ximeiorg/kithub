# Kithub

[English](README.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [한국어](README.ko.md)

Kotlin + Jetpack Compose로 작성된 GitHub 클라이언트입니다. 저장소 둘러보기, Issue 및 Pull Request 추적, Actions 및 Releases 확인까지—몰입감 있는 유리 상단 바, 다크 모드, 6개 UI 언어, 8가지 테마 색상을 지원합니다.

## 스크린샷

| 홈 | 저장소 |
| --- | --- |
| ![](screenshots/home.png) | ![](screenshots/repo.png) |

| README 렌더링 | Issue |
| --- | --- |
| ![](screenshots/readme.png) | ![](screenshots/issues.png) |

| Actions | Pull Request |
| --- | --- |
| ![](screenshots/workflows.png) | ![](screenshots/pull_requests.png) |

| 테마 색상 | 언어 선택 |
| --- | --- |
| ![](screenshots/theme.png) | ![](screenshots/language.png) |

## 기능

- **저장소 탐색**: 저장소 홈(언어 분포, 스타 / 포크 / Issue 통계), 파일 트리 및 코드 뷰어, 커밋 이력, 기여자
- **README 렌더링**: WebView + marked.js 기반 GitHub급 조판—테이블 / 코드 블록 / 상대 링크 모두 지원
- **Issue / Pull Request**: 목록 필터(전체 / 열림 / 닫힘), Markdown 렌더링 상세 페이지, 저장소에서 바로 Issue 생성
- **Actions**: 워크플로 목록 및 실행 이력, GitHub 의미 상태 색상
- **Releases**: Markdown 렌더링 릴리스 노트, 긴 본문 접기, 자산 유형별 아이콘 및 다운로드 수
- **검색**: 저장소 / Issue 전체 검색
- **테마**: 몰입감 있는 유리 상단 바, 라이트 / 다크 / 시스템 따르기, 8가지 테마 색상(Material You 다이내믹 컬러 포함)
- **다국어**:简体中文, 繁體中文(大陆 / 港), 日本語, 한국어, English

## 설치

[Releases](../../releases)에서 서명된 APK를 내려받아 설치하세요.

## 소스 빌드

- JDK 17, Android SDK(compileSdk 37)
- `./gradlew assembleDebug`는 디버그 빌드, `./gradlew assembleRelease`는 서명되지 않은 릴리스 빌드

`v*.*.*` 형식의 태그를 push하면 GitHub Actions가 실행됩니다. 서명 secrets을 `app/keystore.properties`에 주입해 Gradle이 릴리스 APK에 서명하고 Release를 자동 생성합니다. 서명은 저장소 secrets(`SIGNING_KEY` / `KEY_STORE_PASSWORD` / `ALIAS` / `KEY_PASSWORD`)으로 설정하며 keystore는 저장소에 넣지 않습니다.

## 라이선스

[GPL-3.0](LICENSE)
