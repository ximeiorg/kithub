package com.kingzcheung.kithub.presentation.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.kingzcheung.kithub.LocalStrings
import com.kingzcheung.kithub.domain.model.NotificationReason
import com.kingzcheung.kithub.domain.model.NotificationThread
import com.kingzcheung.kithub.presentation.ui.components.*
import com.kingzcheung.kithub.presentation.ui.components.GlassTopBarExpandedHeight
import com.kingzcheung.kithub.presentation.ui.components.rememberGlassLayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kingzcheung.kithub.presentation.viewmodel.NotificationsViewModel
import com.kingzcheung.kithub.util.NotificationDestination
import com.kingzcheung.kithub.util.notificationDestination
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    viewModel: NotificationsViewModel = hiltViewModel(),
    onNavigateToSubject: (NotificationThread) -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val density = LocalDensity.current
    val navBarBottom = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    val listBackdrop = rememberGlassLayerBackdrop(MaterialTheme.colorScheme.background)
    var showMarkAllDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    
    LaunchedEffect(state.actionError) {
        state.actionError?.let { error ->
            snackbarHostState.showSnackbar(error)
            viewModel.clearActionMessage()
        }
    }
    
    LaunchedEffect(state.actionSuccess) {
        state.actionSuccess?.let { success ->
            snackbarHostState.showSnackbar(success)
            viewModel.clearActionMessage()
        }
    }
    
    val topBarHeight = with(density) { WindowInsets.statusBars.getTop(density).toDp() } + GlassTopBarExpandedHeight
    val topAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Box(Modifier.fillMaxSize()) {
        if (state.loading && state.notifications.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topBarHeight),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (state.error != null && state.notifications.isEmpty()) {
            ErrorState(
                message = state.error ?: strings.getUnknown(context),
                onRetry = { viewModel.loadNotifications() },
                modifier = Modifier.padding(top = topBarHeight)
            )
        } else if (state.notifications.isEmpty()) {
            EmptyState(
                message = if (state.showAll) strings.getNoResults(context) else strings.getNoUnreadNotifications(context),
                modifier = Modifier.padding(top = topBarHeight),
                action = {
                    if (!state.showAll) {
                        TextButton(onClick = { viewModel.toggleShowAll() }) {
                            Text(strings.getShowAllNotifications(context))
                        }
                    }
                }
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(listBackdrop)
                    .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)
                    .padding(top = 0.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = topBarHeight,
                    end = 16.dp,
                    bottom = 96.dp + navBarBottom
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.notifications, key = { it.id }) { notification ->
                    NotificationCard(
                        notification = notification,
                        onClick = {
                            val destination = notificationDestination(notification.subject)
                            if (destination !is NotificationDestination.Unsupported) {
                                // 与官方 App 一致：打开 subject 的同时标记已读
                                viewModel.markAsRead(notification.id)
                                if (destination is NotificationDestination.Release) {
                                    // 网页端 /releases/{id} 会 404，先按 id 查 html_url
                                    scope.launch {
                                        viewModel.resolveReleaseWebUrl(
                                            destination.owner,
                                            destination.repo,
                                            destination.releaseId
                                        )?.let { openUrl(context, it) }
                                    }
                                } else {
                                    onNavigateToSubject(notification)
                                }
                            }
                        },
                        onMarkAsRead = { viewModel.markAsRead(notification.id) },
                        onMarkAsDone = { viewModel.markAsDone(notification.id) },
                        strings = strings,
                        context = context
                    )
                }
                
                if (state.hasMore) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.loading) {
                                CircularProgressIndicator()
                            } else {
                                TextButton(onClick = { viewModel.loadMoreNotifications() }) {
                                    Text(strings.getLoadMore(context))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 可折叠大标题玻璃顶栏：下滑收缩、紧凑条吸附顶部
        CollapsingGlassTopBar(
            modifier = Modifier.align(Alignment.TopStart),
            backdrop = listBackdrop,
            scrollBehavior = topAppBarScrollBehavior,
            title = { Text(strings.getNotifications(context)) },
            actions = {
                IconButton(onClick = { viewModel.toggleShowAll() }) {
                    Icon(
                        imageVector = if (state.showAll) Icons.Default.FilterList else Icons.Default.FilterAlt,
                        contentDescription = if (state.showAll) strings.getShowUnreadOnly(context) else strings.getShowAll(context)
                    )
                }
                IconButton(onClick = { showMarkAllDialog = true }) {
                    Icon(Icons.Default.CheckCircle, contentDescription = strings.getMarkAllRead(context))
                }
            }
        )
        }
    }
    
    if (showMarkAllDialog) {
        AlertDialog(
            onDismissRequest = { showMarkAllDialog = false },
            title = { Text(strings.getMarkAllReadTitle(context)) },
            text = { Text(strings.getMarkAllReadMessage(context)) },
            confirmButton = {
                Button(onClick = {
                    showMarkAllDialog = false
                    viewModel.markAllAsRead()
                }) {
                    Text(strings.getMarkAllRead(context))
                }
            },
            dismissButton = {
                TextButton(onClick = { showMarkAllDialog = false }) {
                    Text(strings.getCancel(context))
                }
            }
        )
    }
}

@Composable
fun NotificationCard(
    notification: NotificationThread,
    onClick: () -> Unit,
    onMarkAsRead: () -> Unit,
    onMarkAsDone: () -> Unit,
    modifier: Modifier = Modifier,
    strings: com.kingzcheung.kithub.util.Strings,
    context: android.content.Context
) {
    Card(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (notification.unread) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                
                Icon(
                    imageVector = getNotificationTypeIcon(notification.subject.type),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                
                Text(
                    text = notification.repository.fullName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = notification.subject.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NotificationReasonBadge(reason = notification.reason)
                
                Spacer(modifier = Modifier.weight(1f))
                
                IconButton(
                    onClick = onMarkAsRead,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MarkEmailRead,
                        contentDescription = strings.getMarkAsRead(context),
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                IconButton(
                    onClick = onMarkAsDone,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = strings.getMarkAsDone(context),
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationReasonBadge(
    reason: NotificationReason,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color = getReasonColor(reason)
    ) {
        Text(
            text = reason.displayText(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

fun getNotificationTypeIcon(type: String): ImageVector {
    return when (type.lowercase()) {
        "issue" -> Icons.Default.Report
        "pullrequest" -> Icons.Default.Merge
        "commit" -> Icons.Default.Commit
        "release" -> Icons.Default.NewReleases
        "discussion" -> Icons.Default.Forum
        else -> Icons.Default.Notifications
    }
}

fun getReasonColor(reason: NotificationReason): androidx.compose.ui.graphics.Color {
    return when (reason) {
        NotificationReason.Mention,
        NotificationReason.TeamMention -> androidx.compose.ui.graphics.Color(0xFFE91E63)
        NotificationReason.Assign,
        NotificationReason.ReviewRequested -> androidx.compose.ui.graphics.Color(0xFF2196F3)
        NotificationReason.Author -> androidx.compose.ui.graphics.Color(0xFF9C27B0)
        NotificationReason.Comment -> androidx.compose.ui.graphics.Color(0xFF4CAF50)
        NotificationReason.SecurityAlert -> androidx.compose.ui.graphics.Color(0xFFFF5722)
        else -> androidx.compose.ui.graphics.Color.Gray
    }
}