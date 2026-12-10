# Kithub

[English](README.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [한국어](README.ko.md)

A GitHub client built with Kotlin and Jetpack Compose. Browse repositories, track issues and pull requests, watch Actions and Releases — with immersive glass top bars, dark mode, six UI languages and eight theme colors.

## Screenshots

| Home | Repository |
| --- | --- |
| ![](screenshots/home.png) | ![](screenshots/repo.png) |

| README rendering | Issues |
| --- | --- |
| ![](screenshots/readme.png) | ![](screenshots/issues.png) |

| Actions | Pull requests |
| --- | --- |
| ![](screenshots/workflows.png) | ![](screenshots/pull_requests.png) |

| Theme colors | Language selection |
| --- | --- |
| ![](screenshots/theme.png) | ![](screenshots/language.png) |

## Features

- **Repository browsing**: repository home (language breakdown, stars / forks / issues stats), file tree with code viewer, commit history, contributors
- **README rendering**: WebView + marked.js with GitHub-quality typography — tables, code blocks and relative links all work
- **Issues / Pull requests**: list filters (all / open / closed), Markdown-rendered detail pages, create issues straight from a repository
- **Actions**: workflow list and run history with GitHub semantic status colors
- **Releases**: Markdown-rendered notes, long-body collapsing, assets with type-aware icons and download counts
- **Search**: global search across repositories and issues
- **Appearance**: immersive glass top bars, light / dark / system-follow, 8 theme colors (including Material You dynamic color)
- **Languages**: Simplified Chinese, Traditional Chinese (TW / HK), Japanese, Korean, English

## Install

Download a signed APK from [Releases](../../releases) and install it.

## Build from source

- JDK 17, Android SDK (compileSdk 37)
- `./gradlew assembleDebug` for a debug build; `./gradlew assembleRelease` for an unsigned release build

Pushing a `v*.*.*` tag triggers GitHub Actions: signing secrets are injected into `app/keystore.properties`, Gradle signs the release APK and a Release is created automatically. Signing is configured through repository secrets (`SIGNING_KEY` / `KEY_STORE_PASSWORD` / `ALIAS` / `KEY_PASSWORD`); the keystore never enters the repository.

## License

[GPL-3.0](LICENSE)
