package com.kingzcheung.kithub.presentation.viewmodel

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kingzcheung.kithub.data.repository.RepositoryRepository
import com.kingzcheung.kithub.domain.model.Content
import com.kingzcheung.kithub.util.ErrorNotifier
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Base64
import javax.inject.Inject

data class FileViewerState(
    val content: Content? = null,
    val fileContent: String? = null,
    val loading: Boolean = true,
    val editing: Boolean = false,
    val saveError: String? = null
)

@HiltViewModel
class FileViewerViewModel @Inject constructor(
    private val repositoryRepository: RepositoryRepository,
    private val errorNotifier: ErrorNotifier,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    
    companion object {
        private const val TAG = "FileViewerViewModel"
    }
    
    private val owner: String = savedStateHandle["owner"] ?: ""
    private val repo: String = savedStateHandle["repo"] ?: ""
    private val path: String = URLDecoder.decode(savedStateHandle["path"] ?: "", StandardCharsets.UTF_8.name())
    private val branch: String? = savedStateHandle["branch"]
    
    private val _state = MutableStateFlow(FileViewerState())
    val state: StateFlow<FileViewerState> = _state.asStateFlow()
    
    init {
        loadFile()
    }
    
    fun loadFile() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            try {
                Log.d(TAG, "Loading file $owner/$repo/$path")
                val file = repositoryRepository.getFileContent(owner, repo, path, branch)
                Log.d(TAG, "File loaded: ${file.name}")
                val decodedContent = file.content?.let { decodeBase64(it) }
                _state.update { 
                    it.copy(
                        content = file,
                        fileContent = decodedContent,
                        loading = false
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading file: ${e.message}", e)
                _state.update { it.copy(loading = false) }
                errorNotifier.showError(e.message ?: "Unknown error") { loadFile() }
            }
        }
    }
    
    fun enterEditing() {
        _state.update { it.copy(editing = true, saveError = null) }
    }
    
    fun exitEditing() {
        _state.update { it.copy(editing = false, saveError = null) }
    }
    
    fun saveContent(newContent: String, commitMessage: String) {
        val file = _state.value.content ?: return
        viewModelScope.launch {
            _state.update { it.copy(loading = true, saveError = null) }
            try {
                val encodedContent = Base64.getEncoder().encodeToString(newContent.toByteArray(Charsets.UTF_8))
                val updatedFile = repositoryRepository.updateFileContent(
                    owner = owner,
                    repo = repo,
                    path = path,
                    message = commitMessage,
                    content = encodedContent,
                    sha = file.sha,
                    branch = branch
                )
                // PUT contents 响应可能不带 content 字段；没有就重新拉一次文件（顺带刷新 sha）
                val decodedContent = updatedFile.content?.let { decodeBase64(it) }
                if (decodedContent == null) {
                    loadFile()
                } else {
                    _state.update {
                        it.copy(
                            content = updatedFile,
                            fileContent = decodedContent,
                            loading = false,
                            editing = false,
                            saveError = null
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error saving file: ${e.message}", e)
                _state.update { it.copy(loading = false, saveError = e.message ?: "Unknown error") }
                errorNotifier.showError(e.message ?: "Unknown error") { saveContent(newContent, commitMessage) }
            }
        }
    }
    
    private fun decodeBase64(encoded: String): String {
        return try {
            val cleaned = encoded.replace("\n", "").trim()
            java.util.Base64.getDecoder().decode(cleaned).toString(Charsets.UTF_8)
        } catch (e: Exception) {
            encoded
        }
    }
}