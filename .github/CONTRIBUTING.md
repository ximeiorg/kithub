# Kithub

基于 GitHub 第三方客户端，Kotlin + Jetpack Compose 构建。

## 功能

- 认证（Device Flow）
- Home / 搜索 / 通知 / Explore / Profile / 设置
- 仓库浏览：代码、文件、Commit、Issue、PR、Release、Workflow、Contributor
- 用户页、Issue/PR 详情（评论 + 变更文件 + diff）、Release 详情页
- README WebView 渲染、Markwon Markdown、液态玻璃顶栏/底栏

## 构建

```bash
# 构建 debug APK
./gradlew :app:assembleDebug

# 安装到设备
android run

# 单元测试
./gradlew :app:test
```

## 技术栈

- **语言**：Kotlin 2.5.0
- **UI**：Jetpack Compose + Material 3
- **网络**：Retrofit + OkHttp + Gson
- **DI**：Hilt
- **存储**：DataStore Preferences
- **图片**：Coil
- **Markdown**：Markwon（文本渲染）+ WebView/marked（README 富文本）
- **玻璃效果**：kyant0/backdrop

## 模板

- [PR 模板](.github/PULL_REQUEST_TEMPLATE.md)
- [Bug 报告](.github/ISSUE_TEMPLATE/bug_report.md)
- [功能建议](.github/ISSUE_TEMPLATE/feature_request.md)