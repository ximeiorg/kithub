package com.kingzcheung.kithub.util

import com.kingzcheung.kithub.domain.model.NotificationSubject
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class NotificationNavigationTest {

    private fun subject(url: String?) = NotificationSubject(
        title = "Some title",
        url = url,
        type = "Issue"
    )

    @Test
    fun `issue subject url maps to in-app issue destination`() {
        val destination = notificationDestination(
            subject("https://api.github.com/repos/octokit/octokit.rb/issues/123")
        )
        assertEquals(
            NotificationDestination.Issue("octokit", "octokit.rb", 123),
            destination
        )
    }

    @Test
    fun `pull request subject url maps to in-app pull request destination`() {
        val destination = notificationDestination(
            subject("https://api.github.com/repos/cli/cli/pulls/32100")
        )
        assertEquals(
            NotificationDestination.PullRequest("cli", "cli", 32100),
            destination
        )
    }

    @Test
    fun `discussion subject url maps to web destination`() {
        val destination = notificationDestination(
            subject("https://api.github.com/repos/cli/cli/discussions/456")
        )
        assertEquals(
            NotificationDestination.Web("https://github.com/cli/cli/discussions/456"),
            destination
        )
    }

    @Test
    fun `release subject url maps to release destination with id`() {
        val destination = notificationDestination(
            subject("https://api.github.com/repos/cli/cli/releases/477394049")
        )
        assertEquals(
            NotificationDestination.Release("cli", "cli", 477394049L),
            destination
        )
    }

    @Test
    fun `http scheme is accepted`() {
        val destination = notificationDestination(
            subject("http://api.github.com/repos/a/b/issues/1")
        )
        assertEquals(NotificationDestination.Issue("a", "b", 1), destination)
    }

    @Test
    fun `null subject url is unsupported`() {
        // CheckSuite 等通知的 subject.url 为 null
        assertIs<NotificationDestination.Unsupported>(notificationDestination(subject(null)))
    }

    @Test
    fun `thread url is unsupported`() {
        assertIs<NotificationDestination.Unsupported>(
            notificationDestination(subject("https://api.github.com/notifications/threads/1"))
        )
    }

    @Test
    fun `non numeric trailing segment is unsupported`() {
        assertIs<NotificationDestination.Unsupported>(
            notificationDestination(subject("https://api.github.com/repos/a/b/issues/abc"))
        )
    }

    @Test
    fun `unknown path kind is unsupported`() {
        assertIs<NotificationDestination.Unsupported>(
            notificationDestination(subject("https://api.github.com/repos/a/b/comments/1"))
        )
    }
}