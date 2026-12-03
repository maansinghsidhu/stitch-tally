# StitchTally — 개인정보 처리방침

**최종 업데이트:** 2026-12-03 · **패키지 ID:** `io.appfactory.stitchtally`

> **언어:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | **한국어** | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 기기 내 로컬 데이터 우선
대바늘 및 코바늘 프로젝트, 연동 반복 카운터, 단 마일스톤, 게이지 계산, 실 보관함 인벤토리는 로컬 Room 및 DataStore 저장소를 사용하여 **100% 사용자 기기 내에서** 실행됩니다.

## 2. 광고 제로 및 추적기 제로
StitchTally에는 **광고 SDK**, **행동 분석 도구**, **서드파티 추적 라이브러리**가 전혀 포함되어 있지 않습니다.

## 3. 오픈소스 오프라인 모드 (`foss` 플레이버)
F-Droid, IzzyOnDroid, GitHub Releases를 통해 배포되는 오픈소스 `foss` 빌드에는 **클라우드 SDK와 네트워크 원격 측정이 전혀 없습니다**. 사용자가 Android 공유를 통해 명시적으로 파일을 공유하지 않는 한 모든 프로젝트, 카운터, JSON/PDF 내보내기는 기기 내에만 엄격히 보관됩니다.

## 4. 선택형 클라우드 동기화 및 AI 도우미 (`play` 플레이버)
계정 로그인은 전적으로 선택 사항입니다. Google Play 빌드에서 Google 또는 이메일로 로그인할 경우:
- 인증은 StitchTally 전용 Identity Platform 테넌트(`stitch-tally-bsqw3`)에 격리됩니다.
- 클라우드 백업 스냅샷은 격리된 StitchTally Firestore 데이터베이스(`stitch-tally`) 내 사용자 UID 아래에만 저장됩니다.
- AI 도안 및 대체실 도우미는 조언 버튼을 명시적으로 탭할 때만 선택 질문을 전송합니다.
- **설정**에서 언제든지 로그아웃하거나 클라우드 계정과 클라우드 백업을 영구 삭제할 수 있습니다.

## 5. 로컬 저장소 제어 및 데이터 이동성
언제든 데이터에 대한 완전한 제어권을 가집니다:
- **설정**에서 모든 프로젝트, 카운터, 마일스톤, 실 보관함을 휴대용 JSON으로 직접 내보낼 수 있습니다.
- Android 공유 시트를 통해 인쇄용 프로젝트 카드 PDF를 내보낼 수 있습니다.
- 탭 한 번으로 임시 내보내기 캐시를 비울 수 있습니다.
- 앱 내에서 언제든 개별 프로젝트나 클라우드 계정을 영구 삭제할 수 있습니다.
