# StitchTally

오프라인 대바늘·코바늘 단수 카운터, 반복 추적기, 게이지 계산기 및 실 보관함 인벤토리. 100% 오픈소스이자 프라이버시 우선 앱입니다.

> **언어:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | **한국어** | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

## 배지
[![GitHub Release](https://img.shields.io/github/v/release/maansinghsidhu/stitch-tally)](https://github.com/maansinghsidhu/stitch-tally/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-blueviolet.svg)](https://f-droid.org)

## 기능
### 무료 플랜
- 무제한 오프라인 프로젝트 및 반복 카운터
- 햅틱 및 실행 취소를 지원하는 대형 촉각 스티치 탭 링
- 복잡한 도안을 위한 연동 반복 카운터
- 화면 켜짐 유지 및 볼륨 버튼 핸즈프리 모드
- 균등 코 간격 계산기 및 게이지 스와치 변환기
- Glance 홈 화면 위젯 및 앱 바로가기
- JSON 백업 및 가져오기

### Pro 플랜
- 단별 도안 메모 및 마일스톤 알림
- 실 보관함 및 염색 로트 보관소
- 실 대체 추정기 및 소요량 계산기
- 인쇄용 프로젝트 카드 PDF 내보내기
- AI 도안 및 대체실 도우미

## 아키텍처 및 기술 스택
- **언어**: Kotlin
- **UI**: Jetpack Compose & Material 3 (Merino Wool Atelier 디자인 정체성)
- **저장소**: Room Database & DataStore
- **위젯**: Glance App Widgets
- **플레이버**: 듀얼 `foss` (추적기 없는 100% 오프라인/F-Droid) 및 `play` (StitchTally 전용 테넌트·DB로 격리된 선택형 Google/이메일 클라우드 동기화 + Gemini AI 폴백)

## 소스에서 빌드하기
```bash
git clone https://github.com/maansinghsidhu/stitch-tally.git
cd stitch-tally
./gradlew assembleFossDebug
```

## 라이선스
Apache License 2.0 - 자세한 내용은 [LICENSE](../../LICENSE)를 참고하세요.
