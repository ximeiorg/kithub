package com.kingzcheung.kithub.presentation.viewmodel

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kingzcheung.kithub.data.repository.PullRequestRepository
import com.kingzcheung.kithub.domain.model.PrFileChange
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PrFilesState(
    val files: List<PrFileChange> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val page: Int = 1,
    val hasMore: Boolean = true
)

@HiltViewModel
class PrFilesViewModel @Inject constructor(
    private val pullRequestRepository: PullRequestRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    companion object {
        private const val TAG = "PrFilesViewModel"
        private const val PER_PAGE = 100
    }

    private val owner: String = savedStateHandle["owner"] ?: ""
    private val repo: String = savedStateHandle["repo"] ?: ""
    private val number: Int = savedStateHandle["number"] ?: 0

    private val _state = MutableStateFlow(PrFilesState())
    val state: StateFlow<PrFilesState> = _state.asStateFlow()

    init {
        loadFiles()
    }

    fun loadFiles() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val files = pullRequestRepository.getFiles(owner, repo, number, page = 1)
                _state.update {
                    it.copy(
                        files = files,
                        loading = false,
                        page = 1,
                        hasMore = files.size >= PER_PAGE
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading files: ${e.message}", e)
                _state.update { it.copy(loading = false, error = e.message) }
            }
        }
    }

    fun loadMoreFiles() {
        viewModelScope.launch {
            val next = _state.value.page + 1
            _state.update { it.copy(loading = true) }
            try {
                val more = pullRequestRepository.getFiles(owner, repo, number, page = next)
                _state.update {
                    it.copy(
                        files = it.files + more,
                        loading = false,
                        page = next,
                        hasMore = more.size >= PER_PAGE
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading more files: ${e.message}", e)
                _state.update { it.copy(loading = false) }
            }
        }
    }
}