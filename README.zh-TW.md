# Kithub

[English](README.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [한국어](README.ko.md)

以 Kotlin + Jetpack Compose 撰寫的 GitHub 用戶端。瀏覽儲存庫、追蹤 Issues 與 Pull Requests、檢視 Actions 和 Releases，具沉浸式玻璃頂欄、跟隨深色模式，支援六種介面語言與八種主題色彩。

## 畫面截圖

| 首頁 | 儲存庫首頁 |
| --- | --- |
| ![](screenshots/home.png) | ![](screenshots/repo.png) |

| README 轉譯 | Issues |
| --- | --- |
| ![](screenshots/readme.png) | ![](screenshots/issues.png) |

| Actions | Pull Requests |
| --- | --- |
| ![](screenshots/workflows.png) | ![](screenshots/pull_requests.png) |

| 主題顏色 | 語言選擇 |
| --- | --- |
| ![](screenshots/theme.png) | ![](screenshots/language.png) |

## 功能

- **儲存庫瀏覽**：儲存庫首頁（語言分佈、星標 / 分支 / 議題統計）、檔案樹與程式碼檢視、提交歷史、貢獻者
- **README 轉譯**：WebView + marked.js，GitHub 同款排版，表格 / 程式碼區塊 / 相對連結均可用
- **Issues / Pull Requests**：清單篩選（全部 / 開啟 / 关闭）、詳情頁內文 Markdown 轉譯、儲存庫內直接新增 Issue
- **Actions**：工作流程清單與執行記錄，GitHub 語意狀態色
- **Releases**：內文 Markdown 轉譯、長文摺疊、附件依類型區分圖示與下載次數
- **搜尋**：儲存庫 / 議題全域搜尋
- **外觀**：沉浸式玻璃頂欄、淺色 / 深色 / 跟隨系統、8 種主題色彩（含 Material You 動態取色）
- **多語言**：简体中文、繁體中文（大陆 / 港）、日本語、한국語、English

## 安裝

至 [Releases](../../releases) 下載簽章 APK 安裝即可。

## 從原始碼建置

- JDK 17、Android SDK（compileSdk 37）
- `./gradlew assembleDebug` 產出除錯包；`./gradlew assembleRelease` 產出未簽章 release 包

推送 `v*.*.*` 格式的 tag 會觸發 GitHub Actions：注入簽章 secrets 後建置簽章 release APK 並自動建立 Release。簽章透過仓库 Secrets 設定（`SIGNING_KEY` / `KEY_STORE_PASSWORD` / `ALIAS` / `KEY_PASSWORD`，寫入 `app/keystore.properties` 由 Gradle 簽章），憑證不入库。

## 授權

[GPL-3.0](LICENSE)
