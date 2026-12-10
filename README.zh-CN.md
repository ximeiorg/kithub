# Kithub

[English](README.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [한국어](README.ko.md)

用 Kotlin + Jetpack Compose 编写的 GitHub 客户端。浏览仓库、追踪 Issues 与 Pull Requests、查看 Actions 和 Releases，沉浸式玻璃顶栏，跟随深色模式，支持六种界面语言与八种主题色。

## 截图

| 首页 | 仓库主页 |
| --- | --- |
| ![](screenshots/home.png) | ![](screenshots/repo.png) |

| README 渲染 | Issues |
| --- | --- |
| ![](screenshots/readme.png) | ![](screenshots/issues.png) |

| Actions | Pull Requests |
| --- | --- |
| ![](screenshots/workflows.png) | ![](screenshots/pull_requests.png) |

| 主题颜色 | 语言选择 |
| --- | --- |
| ![](screenshots/theme.png) | ![](screenshots/language.png) |

## 功能

- **仓库浏览**：仓库主页（语言分布、星标 / 分支 / 议题统计）、文件树与代码查看、提交历史、贡献者
- **README 渲染**：WebView + marked.js，GitHub 同款排版，表格 / 代码块 / 相对链接均可用
- **Issues / Pull Requests**：列表筛选（全部 / 开放 / 关闭）、详情页正文 Markdown 渲染、仓库内直接新建 Issue
- **Actions**：工作流列表与运行记录，GitHub 语义状态色
- **Releases**：正文 Markdown 渲染、长文折叠、附件按类型区分图标与下载次数
- **搜索**：仓库 / 议题全局搜索
- **外观**：沉浸式玻璃顶栏、浅色 / 深色 / 跟随系统、8 种主题色（含 Material You 动态取色）
- **多语言**：简体中文、繁體中文（大陆 / 港）、日本語、한국어、English

## 安装

前往 [Releases](../../releases) 下载签名 APK 安装即可。

## 从源码构建

- JDK 17、Android SDK（compileSdk 37）
- `./gradlew assembleDebug` 产出调试包；`./gradlew assembleRelease` 产出未签名 release 包

推送 `v*.*.*` 格式的 tag 会触发 GitHub Actions：注入签名 secrets 后构建签名 release APK 并自动创建 Release。签名通过仓库 Secrets 配置（`SIGNING_KEY` / `KEY_STORE_PASSWORD` / `ALIAS` / `KEY_PASSWORD`，写入 `app/keystore.properties` 由 Gradle 签名），证书不入库。

## 许可证

[GPL-3.0](LICENSE)
