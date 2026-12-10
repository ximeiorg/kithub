# Kithub 客户端

## 项目简介
这是一个基于 github 第三方客户端，采用 kotlin + jetpack compose 构建。

## 快速开始
优先使用 `android` CLI（Google 官方命令行工具）操作和构建，`./gradlew` 作为兜底。

- 构建： `android build`（等价于 `./gradlew assembleDebug`）
- 构建产物分析： `android analyze app/build/outputs/apk/debug/app-debug.apk`
- 测试： `./gradlew test`（单测）；设备测试用 `android run` 后配合 `android layout` / `android input` 验证
- 安装并启动到设备/模拟器： `android run`（增量安装，比 adb 快）
- 仅安装 APK： `android install app/build/outputs/apk/debug/app-debug.apk`

### 设备与 UI 操作（android CLI）
- 模拟器管理： `android emulator list|create|start|stop`
- 截图检查 UI： `android screen capture -o screen.png`（务必视觉查看返回的 PNG；加 `--annotate` 可标注元素编号）
- UI 结构树： `android layout`（JSON，含元素 bounds/center/interactions）
- 点击/输入： `android input tap <selector>`、`android input text`，或 `adb shell input tap <x> <y>`
- 多设备时加 `--device=<serial>`（serial 用 `adb devices` 查看）

### SDK 与文档（android CLI）
- SDK 包管理： `android sdk list --all`、`android sdk install platforms/android-37@2`、`android sdk update`
- 查 Android 官方文档： `android docs search "<关键词>"`（迁移指南、API 最佳实践等）
- 环境信息： `android info`

## 构建环境
- Gradle 9.9.3 + AGP 9.4.1 + Kotlin 2.5.0（版本目录 `gradle/libs.versions.toml` 统一管理）
- JDK：使用 `JAVA_HOME` 指向的本地 JDK（`org.gradle.java.installations.fromEnv=JAVA_HOME`，禁用 toolchain 自动下载）
- compileSdk 37（minor 2），JVM target 17

## 硬性规则（必须遵守，CI 会验证）

## 工作规则
- 每次只做一个功能点
- 当前功能点端到端验证通过后，才能开始下一个
- 不要在实现功能 A 时"顺便"重构功能 B


## 专题文档

## 每次会话开始时
1. 读 PROGRESS.md 了解当前状态
2. 读 DECISIONS.md 了解重要决策
3. 跑 `android build` 确认仓库处于一致状态
4. 从 PROGRESS.md 的"下一步"部分继续工作

## 每次会话结束前
1. 更新 PROGRESS.md
2. 跑 `android build` 确认一致状态
3. 提交所有已完成的工作