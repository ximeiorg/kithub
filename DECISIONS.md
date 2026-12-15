# DECISIONS

## 2025 - 通知点击跳转（subject 导航）

- **按 subject.url 路径段分派，而非 subject.type**：type 在 schema 里只是 string（实测还有未文档化值），URL 路径 `issues/pulls/discussions/releases` 更稳定；未识别一律 `Unsupported` 不跳转。
- **Issue/PR 走 app 内路由**：MainActivity NavHost 已有 `issue/{owner}/{repo}/{number}` 与 `pr/{owner}/{repo}/{number}`，直接复用（SearchScreen/列表页同款回调模式，从 MainScreen 透传）。
- **Discussion 转 web URL**：无 app 内路由，`api.github.com` → `github.com` 换算后交浏览器（`openUrl`）。
- **Release 先查 html_url**：实测网页端 `github.com/{o}/{r}/releases/{id}` 返回 404，只有 `/releases/tag/{tag}` 有效；tag 不在通知 URL 里，故加 `GET repos/{o}/{r}/releases/{id}` 取 `html_url`，失败则不跳转（不退化到列表页，避免误导）。
- **点击即标已读**：与官方 GitHub App 行为一致（打开 thread 即 PATCH 已读）；`Unsupported` 的卡片点击无动作、不标已读。
- **导航回调挂在 MainActivity 而非 MainScreen 内部**：详情路由在顶层 NavHost，MainScreen 的嵌套 NavHost 里没有这些路由，必须经回调上抛（沿用 `onNavigateToIssue` 既有模式）。