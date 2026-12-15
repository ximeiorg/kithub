package com.kingzcheung.kithub.util

import com.kingzcheung.kithub.domain.model.NotificationSubject

/**
 * 通知 subject 的点击跳转目标。
 *
 * - [Issue] / [PullRequest]：走 app 内详情路由（MainActivity NavHost 的
 *   `issue/{owner}/{repo}/{number}` 与 `pr/{owner}/{repo}/{number}`）
 * - [Web]：subject.url 可直接换算成网页地址（如 Discussion），交给浏览器
 * - [Release]：subject.url 只带 API id，网页端 `/releases/{id}` 会 404、
 *   只有 `/releases/tag/{tag}` 有效，所以先按 id 查一次拿 `html_url`
 * - [Unsupported]：没有可用的 subject.url（如 CheckSuite 通知）
 */
sealed interface NotificationDestination {
    data class Issue(val owner: String, val repo: String, val number: Int) : NotificationDestination
    data class PullRequest(val owner: String, val repo: String, val number: Int) : NotificationDestination
    data class Web(val url: String) : NotificationDestination
    data class Release(val owner: String, val repo: String, val releaseId: Long) : NotificationDestination
    data object Unsupported : NotificationDestination
}

private val SUBJECT_URL_PATTERN = Regex(
    """^https?://api\.github\.com/repos/([^/]+)/([^/]+)/(issues|pulls|discussions|releases)/(\d+)$"""
)

/**
 * 把通知 subject 的 API URL 解析成跳转目标。
 * subject.url 形如 `https://api.github.com/repos/{owner}/{repo}/issues/123`，
 * 按路径段（而非 subject.type）分派，未识别的一律视为 [NotificationDestination.Unsupported]。
 */
fun notificationDestination(subject: NotificationSubject): NotificationDestination {
    val url = subject.url ?: return NotificationDestination.Unsupported
    val match = SUBJECT_URL_PATTERN.matchEntire(url) ?: return NotificationDestination.Unsupported
    val (owner, repo, kind, number) = match.destructured
    return when (kind) {
        "issues" -> NotificationDestination.Issue(owner, repo, number.toInt())
        "pulls" -> NotificationDestination.PullRequest(owner, repo, number.toInt())
        "discussions" -> NotificationDestination.Web("https://github.com/$owner/$repo/discussions/$number")
        "releases" -> NotificationDestination.Release(owner, repo, number.toLong())
        else -> NotificationDestination.Unsupported
    }
}