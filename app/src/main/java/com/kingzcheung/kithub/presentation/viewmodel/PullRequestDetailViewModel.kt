package com.kingzcheung.kithub.presentation.viewmodel

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kingzcheung.kithub.data.repository.IssueRepository
import com.kingzcheung.kithub.data.repository.PullRequestRepository
import com.kingzcheung.kithub.domain.model.CheckRunsSummary
import com.kingzcheung.kithub.domain.model.IssueComment
import com.kingzcheung.kithub.domain.model.PrFileChange
import com.kingzcheung.kithub.domain.model.PullRequest
import com.kingzcheung.kithub.util.ErrorNotifier
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PullRequestDetailState(
    val pullRequest: PullRequest? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val owner: String = "",
    val repo: String = "",
    val comments: List<IssueComment> = emptyList(),
    val commentsLoading: Boolean = false,
    val commentsPage: Int = 1,
    val commentsHasMore: Boolean = false,
    val files: List<PrFileChange> = emptyList(),
    val filesLoading: Boolean = false,
    val filesPage: Int = 1,
    val filesHasMore: Boolean = false,
    val mergeInProgress: Boolean = false,
    val showMergeDialog: Boolean = false,
    val checksSummary: CheckRunsSummary? = null
)

@HiltViewModel
class PullRequestDetailViewModel @Inject constructor(
    private val pullRequestRepository: PullRequestRepository,
    private val issueRepository: IssueRepository,
    private val errorNotifier: ErrorNotifier,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    companion object {
        private const val TAG = "PullRequestDetailViewModel"
        private const val PER_PAGE = 100
    }

    private val owner: String = savedStateHandle["owner"] ?: ""
    private val repo: String = savedStateHandle["repo"] ?: ""
    private val number: Int = savedStateHandle["number"] ?: 0

    private val _state = MutableStateFlow(PullRequestDetailState())
    val state: StateFlow<PullRequestDetailState> = _state.asStateFlow()

    init {
        loadPullRequest()
        loadComments()
        loadFiles()
    }

    fun loadPullRequest() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                Log.d(TAG, "Loading PR $owner/$repo#$number")
                val pr = pullRequestRepository.getPullRequest(owner, repo, number)
                Log.d(TAG, "PR loaded: ${pr.title}")
                _state.update {
                    it.copy(pullRequest = pr, loading = false, error = null, owner = owner, repo = repo)
                }
                loadCheckRuns(pr.head.sha)
            } catch (e: Exception) {
                Log.e(TAG, "Error loading PR: ${e.message}", e)
                _state.update { it.copy(loading = false, error = e.message) }
            }
        }
    }

    fun loadComments() {
        viewModelScope.launch {
            _state.update { it.copy(commentsLoading = true) }
            try {
                val comments = issueRepository.getComments(owner, repo, number, page = 1)
                _state.update {
                    it.copy(
                        comments = comments,
                        commentsLoading = false,
                        commentsPage = 1,
                        commentsHasMore = comments.size >= PER_PAGE
                    )
                }
            } catch (e: Exception) {
                // 评论加载失败不阻塞正文展示，仅静默降级
                Log.e(TAG, "Error loading comments: ${e.message}", e)
                _state.update { it.copy(commentsLoading = false) }
            }
        }
    }

    fun loadMoreComments() {
        viewModelScope.launch {
            val next = _state.value.commentsPage + 1
            _state.update { it.copy(commentsLoading = true) }
            try {
                val more = issueRepository.getComments(owner, repo, number, page = next)
                _state.update {
                    it.copy(
                        comments = it.comments + more,
                        commentsLoading = false,
                        commentsPage = next,
                        commentsHasMore = more.size >= PER_PAGE
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading more comments: ${e.message}", e)
                _state.update { it.copy(commentsLoading = false) }
            }
        }
    }

    fun loadFiles() {
        viewModelScope.launch {
            _state.update { it.copy(filesLoading = true) }
            try {
                val files = pullRequestRepository.getFiles(owner, repo, number, page = 1)
                _state.update {
                    it.copy(
                        files = files,
                        filesLoading = false,
                        filesPage = 1,
                        filesHasMore = files.size >= PER_PAGE
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading files: ${e.message}", e)
                _state.update { it.copy(filesLoading = false) }
            }
        }
    }

    fun loadMoreFiles() {
        viewModelScope.launch {
            val next = _state.value.filesPage + 1
            _state.update { it.copy(filesLoading = true) }
            try {
                val more = pullRequestRepository.getFiles(owner, repo, number, page = next)
                _state.update {
                    it.copy(
                        files = it.files + more,
                        filesLoading = false,
                        filesPage = next,
                        filesHasMore = more.size >= PER_PAGE
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading more files: ${e.message}", e)
                _state.update { it.copy(filesLoading = false) }
            }
        }
    }

    fun toggleMergeDialog(show: Boolean) {
        _state.update { it.copy(showMergeDialog = show) }
    }

    /** head sha 的 check-runs 摘要；失败静默降级（合并框不显示检查行） */
    private fun loadCheckRuns(sha: String) {
        if (sha.isEmpty()) return
        viewModelScope.launch {
            try {
                val summary = pullRequestRepository.getCheckRunsSummary(owner, repo, sha)
                _state.update { it.copy(checksSummary = summary) }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading check runs: ${e.message}", e)
            }
        }
    }

    /**
     * 按选定方式合并 PR；commit title 缺省用 PR 标题（与 GitHub 网页一致）。
     * 结果 message（成功/不可合并）经 ErrorNotifier 走全局 snackbar，成功后重载 PR 刷新徽章。
     */
    fun mergePullRequest(mergeMethod: String) {
        if (_state.value.mergeInProgress) return
        viewModelScope.launch {
            _state.update { it.copy(mergeInProgress = true) }
            val title = _state.value.pullRequest?.title ?: "Merge pull request #$number"
            val (merged, message) = try {
                pullRequestRepository.mergePullRequest(owner, repo, number, title, mergeMethod)
            } catch (e: Exception) {
                Log.e(TAG, "Error merging PR: ${e.message}", e)
                Pair(false, e.message ?: "Merge failed")
            }
            _state.update { it.copy(mergeInProgress = false, showMergeDialog = false) }
            errorNotifier.showMessage(message)
            if (merged) loadPullRequest()
        }
    }
}