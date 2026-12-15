package com.kingzcheung.kithub.presentation.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kingzcheung.kithub.data.repository.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotificationsBadgeState(
    val unreadCount: Int = 0,
    val overflow: Boolean = false,
    val loaded: Boolean = false
)

/**
 * 底栏通知角标计数源（"main" 栈作用域，活到主栈销毁）。
 * 未读数取 `GET /notifications?all=false` 第一页条数（通知接口单页上限 50，满页显示 50+）。
 * 刷新时机：init / 回到前台 / 离开通知 tab（捡回 app 内的标已读）。失败保留旧计数。
 */
@HiltViewModel
class NotificationsBadgeViewModel @Inject constructor(
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    companion object {
        private const val TAG = "NotificationsBadgeViewModel"
        private const val PER_PAGE = 50
    }

    private val _state = MutableStateFlow(NotificationsBadgeState())
    val state: StateFlow<NotificationsBadgeState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            try {
                val unread = notificationRepository.getNotifications(all = false, page = 1)
                _state.update {
                    it.copy(
                        unreadCount = unread.size,
                        overflow = unread.size >= PER_PAGE,
                        loaded = true
                    )
                }
            } catch (e: Exception) {
                Log.d(TAG, "Badge refresh failed: ${e.message}")
            }
        }
    }
}