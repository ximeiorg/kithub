# Kithub

[English](README.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [한국어](README.ko.md)

Kotlin + Jetpack Compose で書かれた GitHub クライアント。リポジトリの閲覧、Issue と Pull Request の追跡、Actions と Releases の確認ができます。イママーシブなガラス製トップバー、ダークモード対応、6 言語の UI、8 通りのテーマカラー。

## スクリーンショット

| ホーム | リポジトリ |
| --- | --- |
| ![](screenshots/home.png) | ![](screenshots/repo.png) |

| README 表示 | Issue |
| --- | --- |
| ![](screenshots/readme.png) | ![](screenshots/issues.png) |

| Actions | Pull Request |
| --- | --- |
| ![](screenshots/workflows.png) | ![](screenshots/pull_requests.png) |

| テーマカラー | 言語選択 |
| --- | --- |
| ![](screenshots/theme.png) | ![](screenshots/language.png) |

## 機能

- **リポジトリ閲覧**：リポジトリホーム（言語構成、スター / フォーク / Issue 統計）、ファイルツリーとコードビューア、コミット履歴、貢献者
- **README 表示**：WebView + marked.js による GitHub と同じ品質の組版。テーブル / コードブロック / 相対リンクも利用可能
- **Issue / Pull Request**：一覧フィルタ（すべて / オープン / クローズ）、Markdown 描画の詳細ページ、リポジトリ内から直接 Issue 作成
- **Actions**：ワークフロー一覧と実行履歴、GitHub のセマンティックな状態色
- **Releases**：Markdown 描画のリリースノート、長文の折りたたみ、アセットは種類に応じたアイコンとダウンロード数
- **検索**：リポジトリ / Issue のグローバル検索
- **外観**：イママーシブなガラス製トップバー、ライト / ダーク / システム追従、8 通りのテーマカラー（Material You のダイナミックカラーを含む）
- **多言語**：简体中文、繁體中文（大陆 / 港）、日本語、한국어、English

## インストール

[Releases](../../releases) から署名済み APK をダウンロードしてインストールしてください。

## ソースからのビルド

- JDK 17、Android SDK（compileSdk 37）
- `./gradlew assembleDebug` でデバッグビルド、`./gradlew assembleRelease` で未署名のリリースビルド

`v*.*.*` 形式のタグを push すると GitHub Actions が起動します。署名 secrets を `app/keystore.properties` に注入し、Gradle がリリース APK に署名して Release を自動作成します。署名はリポジトリ secrets（`SIGNING_KEY` / `KEY_STORE_PASSWORD` / `ALIAS` / `KEY_PASSWORD`）で設定し、keystore はリポジトリに含めません。

## ライセンス

[GPL-3.0](LICENSE)
