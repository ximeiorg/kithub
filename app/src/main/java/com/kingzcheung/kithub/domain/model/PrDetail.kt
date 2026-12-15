package com.kingzcheung.kithub.domain.model

/** PR/Issue 会话里的一条评论（`issues/{n}/comments`） */
data class IssueComment(
    val id: Long,
    val user: UserBrief? = null,
    val body: String,
    val createdAt: String,
    val updatedAt: String,
    val htmlUrl: String? = null
)

/** PR 变更文件（`pulls/{n}/files`） */
data class PrFileChange(
    val filename: String,
    val status: String,
    val additions: Int,
    val deletions: Int,
    val changes: Int,
    val patch: String? = null,
    val previousFilename: String? = null
)

enum class DiffLineKind { Context, Added, Removed, Hunk }

/** check-runs 摘要（合并前置条件展示：通过/失败/未完成计数） */
data class CheckRunsSummary(
    val total: Int = 0,
    val success: Int = 0,
    val failure: Int = 0,
    val pending: Int = 0
)

/**
 * 把 unified diff 的 patch 拆成 (行类型, 原文) 列表，供 UI 上色。
 * `@@` 开头为 hunk 头，`+`/`-` 开头为增/删行，其余（含 `\ No newline...`）为上下文。
 */
fun parseDiffPatch(patch: String): List<Pair<DiffLineKind, String>> {
    if (patch.isEmpty()) return emptyList()
    return patch.split("\n").map { line ->
        val kind = when {
            line.startsWith("@@") -> DiffLineKind.Hunk
            line.startsWith("+") -> DiffLineKind.Added
            line.startsWith("-") -> DiffLineKind.Removed
            else -> DiffLineKind.Context
        }
        kind to line
    }
}