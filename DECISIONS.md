# DECISIONS

## 2025 - Release 详情页（通知 app 内落地）

- **动机**：真机唯一一条未读通知是 Release 类，点击只能查 html_url 开浏览器（网页 `/releases/{id}` 404 的兑底本来只为浏览器路径存在）。加单条 Release 详情页作为 app 内落地，浏览器降为顶栏逃生口。
- **路由参数 releaseId 用 StringType + VM 里 `toLongOrNull`**：Nav 的 Long 类型参数麻烦，与 `workflow_runs` 的 workflowId 同款处理。
- **复用优先**：Assets 行直接用 ReleasesListScreen 同包的 `AssetItem`（下载本来就走 browser_download_url）；正文折叠/展开、chip、相对时间全部沿用列表页现成模式与 string（assets_format/expand_body/pre_release/draft_label…），唯一新 string 是 `open_in_browser`（顶栏逃生口 contentDescription）。
- **删旧接线**：NotificationsScreen 点击里的 Release 特例（scope.launch + resolveReleaseWebUrl + openUrl）与 VM 的 resolve 方法一并删除；`GitHubApi.getRelease`/`ReleaseRepository.getRelease` 保留给详情页 VM。Discussion 仍走 Web 分支开浏览器（无 app 内路由）。
- **状态设计**：`ReleaseDetailState(owner, repo, release, loading, error)`；owner/repo 进 state 供 MarkwonText 重写相对图片 URL（与 PR 详情同款理由）。

## 2025 - 合并方式对话框空选项修复（Gson 默认值陷阱）

- **现象**：真机合并对话框只剩标题 + Cancel，三个合并方式选项全隐（门控 `repoFlags?.allowXxxMerge != false` 本该在 null 时全显示）。
- **根因**：curl 实证 pulls 端点的嵌套 `base.repo` 不含 `allow_squash_merge`/`allow_merge_commit`/`allow_rebase_merge` 三键（完整 repo 对象才有）；而 Gson 经 Unsafe 实例化 Kotlin data class **不走构造默认值**，非空 `Boolean = true` 缺键 → `false` → 三门控全假。
- **修复**：RepositoryDto 三字段改 `Boolean? = null`，`toDomain()` 里 `?: true` 回退。门控语义不变：键缺失 → null → true → 显示；完整 repo 响应显式 false → 隐藏。不另查 `GET repos/{o}/{r}`（多一次请求，收益为零）。
- **教训**：Gson 反序列化的 Kotlin data class，**非空字段别指望默认值**——要么可空 + 映射层回退，要么接受缺键为零值/false。`allow_*_merge` 这类「响应里可能有可能没有」的字段一律可空。
- **选项行设计**（真机复验后重做）：裸文本 Surface 行 → 图标 + label 的卡片行（`Merge`/`MergeType`/`CallSplit` 图标，material-extended 集）；`mergeInProgress` 期间三选项整体 `enabled=false` + alpha 0.5（防连点重复提交 merge）；选项列尾加 `HorizontalDivider` 与 Cancel 操作行分层——原先 Cancel 与选项同 8dp 间距紧贴，视觉上像第四个列表项。Cancel 仍走 `dismissButton`（右置惯例），不搬进 text 列。

## 2025 - 底栏通知角标

- **计数源**：`GET /notifications?all=false` 第一页条数（通知接口无独立 count 端点，单页上限 50 → 满页显 50+）。
- **作用域**：badge VM 挂 "main" 栈入口（hiltViewModel 在 MainScreen 组合层），活到主栈销毁；NotificationsScreen 自己的 VM 是嵌套栈作用域读不到，故独立一个 VM 而不是复用。
- **刷新时机**：init / `repeatOnLifecycle(RESUMED)`（外部标已读/新通知）/ 路由离开通知 tab（捡回 app 内标已读）；打开通知 tab 当时刻意不清零（列表自己显示未读点）。
- **角标 UI**：图标外包 Box + `align(TopEnd)` + offset（Row 内 align 只收 Horizontal，必须包 Box）。

## 2025 - PR 详情：stat 跳转 + 合并操作

- **stat 卡点击跳独立页**（而非页内滚动）：新增 `pr_files/{owner}/{repo}/{number}` 路由 + `PrFilesScreen`/`PrFilesViewModel`（独立分页加载），复用详情页的 `PrFileRow`/`PrDiffView`/展开状态模式；页内 Files section 保留。导航回调沿 `PullRequestDetailScreen → MainActivity` 下发（嵌套 NavHost 陷阱同款模式）。
- **合并走 `PUT pulls/{n}/merge`**：commit title 缺省 PR 标题（与网页一致）；405（不可合并）body 带 message，与 200 一起包成 `Pair<Boolean, String>` 回给 VM；反馈复用 ErrorNotifier 全局 snackbar（不新加页内 SnackbarHost）；成功后重载 PR 让徽章变 Merged。
- **合并方式对话框三选项**：squash/merge/rebase 为 API 字面值；label 加 string 资源（6 locale）而非硬编码英文。选项按仓库 `allow_*_merge` 开关门控（PR 响应 `base.repo` 自带，字段缺失时全显示）。
- **合并前置条件展示**：合并框内三块——check-runs 摘要（`commits/{sha}/check-runs` 客户端分类 success/failure/pending，失败静默不显示）、mergeable_state 四态提示（dirty 红 + 禁用按钮；blocked/unstable/behind 琥珀色警告）、合并按钮；branch protection 细节与 required checks 名单不做（需 org/admin scope），交给 405/422 message 兑底。
- **合并按钮显示条件**：`state == OPEN && !merged && !draft`；mergeable 字段单查时常为 null，不做预判，交给 405 message 兑底。

## 2025 - PR 详情页：评论 + 变更文件列表

- **数据源**：会话评论走 `issues/{n}/comments`，文件走 `pulls/{n}/files`（自带 per-file `patch`）。review comments（行内评审评论）本轮不做，留候选。
- **评论渲染用 MarkwonText**：复用现有组件（表格/HTML/Coil 图片全支持），`hPadPx/vPadPx = 0` 由卡片自己留边；相对图片 URL 用 PR 的 owner/repo/head 分支重写（owner/repo 存进 state）。
- **diff 按文件展开**：`parseDiffPatch` 纯函数拆行分类（Hunk/Added/Removed/Context），UI 逐行上色；展开集合用 `rememberSaveable<List<String>>`（List 可入 Bundle；显式声明 `List<String>` 类型，`+`/`−` 返回的是 List）。
- **加载策略**：评论/文件与 PR 正文并行 launch，失败只静默降级（日志 + 清 loading），不弄脏正文的 error 态；分页 per_page=100，满页才显示 Load More（复用 `getLoadMore`）。
- **不新增 string 资源**：文件 section 头用 `getFilesChanged` + " · N" 拼接，评论 section 头用 `getCommentsFormat(count)`（已带数量且本地化）。
- **From/Into 分支卡片改三行等宽列**：原 `SpaceBetween` 三元素布局下长分支名把 Into 列挤窄（`@ximeorg` 换行、列高不齐）。改为 label 行 / chip 行 / user 行各自 `weight(1f)` + 固定 24dp 箭头列宽对齐；chip 内最多两行省略、用户名单行省略，两列互不挤压。
- **PR 列表路由修复**：`composable("prs")` 里 `onNavigateToPullRequest` 误接了 `onNavigateToIssue`（真机发现：点 PR 行跳进 Issue 详情）。改接 `pr/...` 路由。SearchScreen 同类问题留候选（搜索是独立功能点，不顺手改）。
- **嵌套 NavHost 陷阱**：详情路由（`issue|pr/...`）在 MainActivity 顶层 NavHost，MainScreen 的嵌套 NavHost 里只有 tab 路由；在 MainScreen 内部直接 `navController.navigate("pr/...")` 会 `IllegalArgumentException` 崩进程（真机 crash 实录）。**凡从 MainScreen 跳详情，必须经 MainActivity 下发的回调**（`onNavigateToIssue`/`onNavigateToPullRequest`/`onNavigateToSubject` 同款模式）。

## 2025 - 通知点击跳转（subject 导航）

- **按 subject.url 路径段分派，而非 subject.type**：type 在 schema 里只是 string（实测还有未文档化值），URL 路径 `issues/pulls/discussions/releases` 更稳定；未识别一律 `Unsupported` 不跳转。
- **Issue/PR 走 app 内路由**：MainActivity NavHost 已有 `issue/{owner}/{repo}/{number}` 与 `pr/{owner}/{repo}/{number}`，直接复用（SearchScreen/列表页同款回调模式，从 MainScreen 透传）。
- **Discussion 转 web URL**：无 app 内路由，`api.github.com` → `github.com` 换算后交浏览器（`openUrl`）。
- **Release 先查 html_url**：实测网页端 `github.com/{o}/{r}/releases/{id}` 返回 404，只有 `/releases/tag/{tag}` 有效；tag 不在通知 URL 里，故加 `GET repos/{o}/{r}/releases/{id}` 取 `html_url`，失败则不跳转（不退化到列表页，避免误导）。
- **点击即标已读**：与官方 GitHub App 行为一致（打开 thread 即 PATCH 已读）；`Unsupported` 的卡片点击无动作、不标已读。
- **导航回调挂在 MainActivity 而非 MainScreen 内部**：详情路由在顶层 NavHost，MainScreen 的嵌套 NavHost 里没有这些路由，必须经回调上抛（沿用 `onNavigateToIssue` 既有模式）。