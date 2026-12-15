package com.kingzcheung.kithub.presentation.viewmodel

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kingzcheung.kithub.data.repository.ReleaseRepository
import com.kingzcheung.kithub.domain.model.Release
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReleaseDetailState(
    val owner: String = "",
    val repo: String = "",
    val release: Release? = null,
    val loading: Boolean = true,
    val error: String? = null
)

@HiltViewModel
class ReleaseDetailViewModel @Inject constructor(
    private val releaseRepository: ReleaseRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    companion object {
        private const val TAG = "ReleaseDetailViewModel"
    }

    private val owner: String = savedStateHandle["owner"] ?: ""
    private val repo: String = savedStateHandle["repo"] ?: ""
    private val releaseId: Long = (savedStateHandle["releaseId"] as? String)?.toLongOrNull() ?: 0L

    private val _state = MutableStateFlow(ReleaseDetailState(owner = owner, repo = repo))
    val state: StateFlow<ReleaseDetailState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val release = releaseRepository.getRelease(owner, repo, releaseId)
                _state.update { it.copy(release = release, loading = false) }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading release: ${e.message}", e)
                _state.update { it.copy(loading = false, error = e.message) }
            }
        }
    }
}