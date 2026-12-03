# StitchTally — プライバシーポリシー

**最終更新日:** 2026-12-03 · **パッケージID:** `io.appfactory.stitchtally`

> **言語:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | **日本語** | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 端末内ローカル処理が基本
棒針編み・かぎ針編みのプロジェクト、連動リピートカウンター、段マイルストーン、ゲージ計算、毛糸在庫データは、ローカルの Room および DataStore ストレージを使用して **100% お使いの端末内で** 動作します。

## 2. 広告ゼロ・トラッカーゼロ
StitchTally には **広告SDK**、**行動解析**、**サードパーティ製トラッキングライブラリ** は一切含まれていません。

## 3. オープンソース・オフラインモード（`foss` フレーバー）
F-Droid、IzzyOnDroid、GitHub Releases で配布されるオープンソースの `foss` ビルドには、**クラウドSDKやネットワークテレメトリが一切含まれていません**。Android共有から明示的に出力ファイルを共有しない限り、すべてのプロジェクトやJSON/PDF出力は端末内に厳格に留まります。

## 4. 任意のクラウド同期とAIヘルパー（`play` フレーバー）
アカウントへのログインは完全に任意です。Google Play 版で Google またはメールでサインインした場合：
- 認証は StitchTally 専用の Identity Platform テナント（`stitch-tally-bsqw3`）に隔離されます。
- クラウドバックアップは、隔離された StitchTally 専用 Firestore データベース（`stitch-tally`）内のユーザーUID配下にのみ保存されます。
- AIパターン＆代用糸ヘルパーは、アドバイスボタンをタップした時にのみ任意の質問文を送信します。
- **設定**からいつでもログアウト、またはクラウドアカウントとバックアップを完全に削除できます。

## 5. ローカルストレージ管理とデータポータビリティ
データは常にユーザー自身が完全に管理できます：
- **設定**からすべてのプロジェクト、カウンター、マイルストーン、毛糸在庫をポータブルなJSONとして書き出せます。
- Android共有シート経由で印刷用プロジェクトカードPDFを出力できます。
- ワンタップで一時エクスポートキャッシュを削除できます。
- アプリ内からいつでも個別のプロジェクトやクラウドアカウントを完全に削除できます。
