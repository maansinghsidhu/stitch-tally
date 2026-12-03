# StitchTally

オフラインで使える棒針編み・かぎ針編み用の段数カウンター、リピート管理、ゲージ計算、毛糸在庫アプリ。100%オープンソース＆プライバシー重視設計です。

> **言語:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | **日本語** | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

## バッジ
[![GitHub Release](https://img.shields.io/github/v/release/maansinghsidhu/stitch-tally)](https://github.com/maansinghsidhu/stitch-tally/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-blueviolet.svg)](https://f-droid.org)

## 主な機能
### 無料プラン
- 無制限のオフラインプロジェクト＆リピートカウンター
- 触覚フィードバック＆元に戻す対応の大型ステッチタップリング
- 複雑な編み図に対応する連動リピートカウンター
- 画面常時点灯＆音量ボタンによるハンズフリーモード
- 均等増減目計算機＆ゲージスワッチ変換ツール
- Glanceホーム画面ウィジェット＆アプリショートカット
- JSONバックアップ＆インポート

### Proプラン
- 段ごとのパターンメモ＆マイルストーンアラート
- 毛糸在庫＆染色ロット管理
- 代用糸推定＆必要糸長計算機
- 印刷用プロジェクトカードPDF出力
- AIパターン＆代用糸ヘルパー

## アーキテクチャ＆技術スタック
- **言語**: Kotlin
- **UI**: Jetpack Compose & Material 3（Merino Wool Atelier デザインアイデンティティ）
- **永続化**: Room Database & DataStore
- **ウィジェット**: Glance App Widgets
- **フレーバー**: デュアル `foss`（完全オフライン / トラッカーゼロのF-Droid版）と `play`（StitchTally専用テナント・DBに分離された任意のGoogle/メールクラウド同期＋Gemini AIフォールバック）

## ソースからビルド
```bash
git clone https://github.com/maansinghsidhu/stitch-tally.git
cd stitch-tally
./gradlew assembleFossDebug
```

## ライセンス
Apache License 2.0 - 詳細は [LICENSE](../../LICENSE) をご覧ください。
