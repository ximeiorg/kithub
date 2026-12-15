package com.kingzcheung.kithub.data.remote.dto

import com.google.gson.annotations.SerializedName
import com.kingzcheung.kithub.domain.model.CheckRunsSummary
import com.kingzcheung.kithub.domain.model.IssueComment
import com.kingzcheung.kithub.domain.model.PrFileChange

data class IssueCommentDto(
    val id: Long,
    val user: UserBriefDto? = null,
    val body: String = "",
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("updated_at") val updatedAt: String,
    @SerializedName("html_url") val htmlUrl: String? = null
) {
    fun toDomain(): IssueComment = IssueComment(
        id = id,
        user = user?.toDomain(),
        body = body,
        createdAt = createdAt,
        updatedAt = updatedAt,
        htmlUrl = htmlUrl
    )
}

data class PrFileDto(
    val filename: String,
    val status: String = "",
    val additions: Int = 0,
    val deletions: Int = 0,
    val changes: Int = 0,
    val patch: String? = null,
    @SerializedName("previous_filename") val previousFilename: String? = null
) {
    fun toDomain(): PrFileChange = PrFileChange(
        filename = filename,
        status = status,
        additions = additions,
        deletions = deletions,
        changes = changes,
        patch = patch,
        previousFilename = previousFilename
    )
}

data class MergePullRequestRequest(
    @SerializedName("commit_title") val commitTitle: String,
    @SerializedName("merge_method") val mergeMethod: String
)

data class MergeResultDto(
    val sha: String? = null,
    val merged: Boolean = false,
    val message: String = ""
)

data class CheckRunsDto(
    @SerializedName("total_count") val totalCount: Int = 0,
    @SerializedName("check_runs") val checkRuns: List<CheckRunDto> = emptyList()
) {
    fun toSummary(): CheckRunsSummary {
        var success = 0
        var failure = 0
        var pending = 0
        checkRuns.forEach { run ->
            when {
                run.status != "completed" -> pending++
                run.conclusion in setOf("success", "neutral", "skipped") -> success++
                else -> failure++
            }
        }
        return CheckRunsSummary(
            total = checkRuns.size,
            success = success,
            failure = failure,
            pending = pending
        )
    }
}

data class CheckRunDto(
    val status: String = "",
    val conclusion: String? = null
)