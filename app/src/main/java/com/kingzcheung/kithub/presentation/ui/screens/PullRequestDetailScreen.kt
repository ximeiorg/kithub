package com.kingzcheung.kithub.presentation.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.kingzcheung.kithub.LocalStrings
import com.kingzcheung.kithub.domain.model.PullRequest
import com.kingzcheung.kithub.domain.model.PullRequestBranch
import com.kingzcheung.kithub.domain.model.DiffLineKind
import com.kingzcheung.kithub.domain.model.IssueComment
import com.kingzcheung.kithub.domain.model.PrFileChange
import com.kingzcheung.kithub.domain.model.parseDiffPatch
import com.kingzcheung.kithub.presentation.ui.components.ImmersiveTopBar
import com.kingzcheung.kithub.presentation.ui.components.MarkwonText
import com.kingzcheung.kithub.presentation.ui.components.UserAvatar
import com.kingzcheung.kithub.presentation.ui.components.formatRelativeTime
import com.kingzcheung.kithub.presentation.ui.components.immersiveTopBarContentPadding
import com.kingzcheung.kithub.presentation.ui.components.rememberGlassLayerBackdrop
import com.kingzcheung.kithub.presentation.ui.components.rememberImmersiveMaterialFraction
import com.kingzcheung.kithub.presentation.viewmodel.PullRequestDetailState
import com.kingzcheung.kithub.presentation.viewmodel.PullRequestDetailViewModel
import com.kyant.backdrop.backdrops.layerBackdrop

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PullRequestDetailScreen(
    onNavigateToUser: (String) -> Unit = {},
    onNavigateBack: () -> Unit = {},
    onNavigateToPrFiles: (String, String, Int) -> Unit = { _, _, _ -> },
    viewModel: PullRequestDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val strings = LocalStrings.current

    // 沉浸式顶栏：内容铺到状态栏下，滚动时栏面渐显渐变模糊
    val listState = rememberLazyListState()
    val listBackdrop = rememberGlassLayerBackdrop(MaterialTheme.colorScheme.background)
    val materialFraction = rememberImmersiveMaterialFraction(listState)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (state.loading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (state.error != null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Error,
                        contentDescription = strings.getUnknown(context),
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = state.error!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { viewModel.loadPullRequest() }) {
                        Text(strings.getRetry(context))
                    }
                }
            }
        } else if (state.pullRequest != null) {
            PullRequestDetailContent(
                state = state,
                listState = listState,
                listBackdrop = listBackdrop,
                onNavigateToUser = onNavigateToUser,
                strings = strings,
                context = context,
                onLoadMoreComments = { viewModel.loadMoreComments() },
                onLoadMoreFiles = { viewModel.loadMoreFiles() },
                onShowMergeDialog = { viewModel.toggleMergeDialog(true) },
                onNavigateToPrFiles = onNavigateToPrFiles
            )
        }

        ImmersiveTopBar(
            modifier = Modifier.align(Alignment.TopStart),
            backdrop = listBackdrop,
            materialFraction = materialFraction,
            navigationIcon = {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = strings.getBack(context))
                }
            },
            title = {
                if (state.pullRequest != null) {
                    Text(
                        text = "PR #${state.pullRequest!!.number}",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            },
            actions = {
                if (state.pullRequest != null) {
                    IconButton(onClick = {}) {
                        Icon(Icons.Default.Share, contentDescription = strings.getShare(context))
                    }
                }
            }
        )
    }

    if (state.showMergeDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.toggleMergeDialog(false) },
            title = { Text(strings.getMergePullRequest(context)) },
            confirmButton = {},
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // 仓库设置决定哪些方式可用；字段缺失（null）时全显示
                    val repoFlags = state.pullRequest?.base?.repo
                    val mergeEnabled = !state.mergeInProgress
                    if (repoFlags?.allowSquashMerge != false) {
                        MergeMethodOption(
                            icon = Icons.Default.Merge,
                            label = strings.getMergeSquash(context),
                            enabled = mergeEnabled
                        ) { viewModel.mergePullRequest("squash") }
                    }
                    if (repoFlags?.allowMergeCommit != false) {
                        MergeMethodOption(
                            icon = Icons.Default.MergeType,
                            label = strings.getMergeCommit(context),
                            enabled = mergeEnabled
                        ) { viewModel.mergePullRequest("merge") }
                    }
                    if (repoFlags?.allowRebaseMerge != false) {
                        MergeMethodOption(
                            icon = Icons.Default.CallSplit,
                            label = strings.getMergeRebase(context),
                            enabled = mergeEnabled
                        ) { viewModel.mergePullRequest("rebase") }
                    }
                    if (state.mergeInProgress) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.toggleMergeDialog(false) }) {
                    Text(strings.getCancel(context))
                }
            }
        )
    }
}

@Composable
fun PullRequestDetailContent(
    state: PullRequestDetailState,
    listState: androidx.compose.foundation.lazy.LazyListState,
    listBackdrop: com.kyant.backdrop.backdrops.LayerBackdrop,
    onNavigateToUser: (String) -> Unit = {},
    strings: com.kingzcheung.kithub.util.Strings,
    context: android.content.Context,
    onLoadMoreComments: () -> Unit = {},
    onLoadMoreFiles: () -> Unit = {},
    onShowMergeDialog: () -> Unit = {},
    onNavigateToPrFiles: (String, String, Int) -> Unit = { _, _, _ -> }
) {
    val pullRequest = state.pullRequest ?: return
    // 展开查看 diff 的文件名集合（List 可被 Bundle 保存）
    var expandedFiles by rememberSaveable { mutableStateOf<List<String>>(mutableListOf()) }
    val barPadding = immersiveTopBarContentPadding()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .layerBackdrop(listBackdrop),
        state = listState,
        contentPadding = PaddingValues(
            top = barPadding.calculateTopPadding() + 8.dp,
            start = 16.dp,
            end = 16.dp,
            bottom = 16.dp
        )
    ) {
        item {
            PullRequestHeader(pullRequest = pullRequest, strings = strings, context = context)
        }
        
        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
        
        item {
            PullRequestBranchInfo(pullRequest = pullRequest, strings = strings, context = context)
        }
        
        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
        
        item {
            PullRequestMetaInfo(pullRequest = pullRequest, onNavigateToUser = onNavigateToUser, strings = strings, context = context)
        }
        
        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
        
        item {
            PullRequestStats(
                pullRequest = pullRequest,
                strings = strings,
                context = context,
                onFilesClick = {
                    // stat 三卡统一跳变更文件独立页
                    onNavigateToPrFiles(state.owner, state.repo, pullRequest.number)
                }
            )
        }
        
        if (pullRequest.labels.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = strings.getLabels(context),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                LabelsRow(labels = pullRequest.labels)
            }
        }
        
        if (pullRequest.body != null && pullRequest.body.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = strings.getDescription(context),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                ) {
                    Text(
                        text = pullRequest.body,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        // ---- Files changed：可展开看单文件 diff ----
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "${strings.getFilesChanged(context)} · ${state.files.size}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (state.filesLoading && state.files.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            }
        }

        items(state.files, key = { it.filename }) { file ->
            PrFileRow(
                file = file,
                expanded = file.filename in expandedFiles,
                onToggle = {
                    expandedFiles = if (file.filename in expandedFiles) {
                        expandedFiles - file.filename
                    } else {
                        expandedFiles + file.filename
                    }
                }
            )
        }

        if (state.filesHasMore) {
            item {
                LoadMoreSectionButton(
                    loading = state.filesLoading,
                    onClick = onLoadMoreFiles,
                    strings = strings,
                    context = context
                )
            }
        }

        // ---- Comments：会话评论（markdown 渲染）----
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = strings.getCommentsFormat(context, state.comments.size),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (state.commentsLoading && state.comments.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            }
        }

        items(state.comments, key = { it.id }) { comment ->
            PrCommentCard(
                comment = comment,
                owner = state.owner,
                repo = state.repo,
                branch = pullRequest.head.ref
            )
        }

        if (state.commentsHasMore) {
            item {
                LoadMoreSectionButton(
                    loading = state.commentsLoading,
                    onClick = onLoadMoreComments,
                    strings = strings,
                    context = context
                )
            }
        }

        // ---- 合并框：前置条件（check-runs 摘要 / mergeable_state 提示）+ 合并按钮 ----
        if (pullRequest.state == com.kingzcheung.kithub.domain.model.IssueState.OPEN &&
            !pullRequest.merged && !pullRequest.draft
        ) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        val checks = state.checksSummary
                        if (checks != null && checks.total > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF3FB950),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${checks.success}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF3FB950)
                                    )
                                }
                                if (checks.failure > 0) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.Cancel,
                                            contentDescription = null,
                                            tint = Color(0xFFF85149),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${checks.failure}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFF85149)
                                        )
                                    }
                                }
                                if (checks.pending > 0) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.Schedule,
                                            contentDescription = null,
                                            tint = Color(0xFFD29922),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${checks.pending}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFD29922)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        val stateHint = when (pullRequest.mergeableState) {
                            "dirty" -> strings.getMergeStateConflicts(context)
                            "blocked" -> strings.getMergeStateBlocked(context)
                            "unstable" -> strings.getMergeStateUnstable(context)
                            "behind" -> strings.getMergeStateBehind(context)
                            else -> null
                        }
                        if (stateHint != null) {
                            Text(
                                text = stateHint,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (pullRequest.mergeableState == "dirty") {
                                    Color(0xFFF85149)
                                } else {
                                    Color(0xFFD29922)
                                }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Button(
                            onClick = onShowMergeDialog,
                            enabled = !state.mergeInProgress && pullRequest.mergeableState != "dirty",
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.getMergePullRequest(context))
                        }
                    }
                }
            }
        }

        if (pullRequest.assignees.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = strings.getAssignees(context),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                AssigneesList(
                    assignees = pullRequest.assignees,
                    onNavigateToUser = onNavigateToUser
                )
            }
        }
        
        item {
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = strings.getCommitsCount(context, pullRequest.commits),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = strings.getCommentsFormat(context, pullRequest.comments),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = strings.getReviewsFormat(context, pullRequest.reviewComments),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun PullRequestHeader(
    pullRequest: PullRequest,
    strings: com.kingzcheung.kithub.util.Strings,
    context: android.content.Context
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        PullRequestStateBadge(
            state = pullRequest.state,
            merged = pullRequest.merged,
            draft = pullRequest.draft,
            strings = strings,
            context = context
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = pullRequest.title,
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PullRequestStateBadge(
    state: com.kingzcheung.kithub.domain.model.IssueState,
    merged: Boolean,
    draft: Boolean,
    strings: com.kingzcheung.kithub.util.Strings,
    context: android.content.Context
) {
    val (color, icon, text) = if (merged) {
        Triple(
            Color(0xFF6F42C1),
            Icons.Default.Merge,
            strings.getMerged(context)
        )
    } else if (draft) {
        Triple(
            Color(0xFF808080),
            Icons.Default.Edit,
            strings.getDraftLabel(context)
        )
    } else when (state) {
        com.kingzcheung.kithub.domain.model.IssueState.OPEN -> Triple(
            Color(0xFF238636),
            Icons.Default.CheckCircle,
            strings.getOpen(context)
        )
        com.kingzcheung.kithub.domain.model.IssueState.CLOSED -> Triple(
            Color(0xFFDA3633),
            Icons.Default.Cancel,
            strings.getClosed(context)
        )
        com.kingzcheung.kithub.domain.model.IssueState.REOPENED -> Triple(
            Color(0xFF238636),
            Icons.Default.Refresh,
            strings.getOpen(context)
        )
    }
    
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.15f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = color,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = color
            )
        }
    }
}

@Composable
fun PullRequestBranchInfo(
    pullRequest: PullRequest,
    strings: com.kingzcheung.kithub.util.Strings,
    context: android.content.Context
) {
    // 箭头列宽三行固定一致，保证 label/chip/user 三行列对齐；
    // 长分支名在 chip 内最多两行省略，用户名单行省略，不再互相挤窄
    val middleWidth = 24.dp
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                BranchLabelText(strings.getFromBranch(context), Modifier.weight(1f))
                Spacer(modifier = Modifier.width(middleWidth))
                BranchLabelText(strings.getIntoBranch(context), Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    BranchChip(pullRequest.head.ref)
                }
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = strings.getIntoBranch(context),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    BranchChip(pullRequest.base.ref)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                BranchUserText(pullRequest.head.user?.login, Modifier.weight(1f))
                Spacer(modifier = Modifier.width(middleWidth))
                BranchUserText(pullRequest.base.user?.login, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BranchLabelText(text: String, modifier: Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

@Composable
private fun BranchChip(ref: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Text(
            text = ref,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun BranchUserText(login: String?, modifier: Modifier) {
    Text(
        text = login?.let { "@$it" } ?: "",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun PullRequestMetaInfo(
    pullRequest: PullRequest,
    onNavigateToUser: (String) -> Unit,
    strings: com.kingzcheung.kithub.util.Strings,
    context: android.content.Context
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = pullRequest.user.avatarUrl,
            contentDescription = pullRequest.user.login,
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = pullRequest.user.login,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = " ${strings.getWantsToMerge(context)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = pullRequest.createdAt,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun PullRequestStats(
    pullRequest: PullRequest,
    strings: com.kingzcheung.kithub.util.Strings,
    context: android.content.Context,
    onFilesClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StatCard(
            label = strings.getAdditions(context),
            value = "+${pullRequest.additions}",
            color = Color(0xFF238636),
            onClick = onFilesClick
        )
        StatCard(
            label = strings.getDeletions(context),
            value = "-${pullRequest.deletions}",
            color = Color(0xFFDA3633),
            onClick = onFilesClick
        )
        StatCard(
            label = strings.getFilesChanged(context),
            value = "${pullRequest.changedFiles}",
            color = MaterialTheme.colorScheme.primary,
            onClick = onFilesClick
        )
    }
}

@Composable
fun StatCard(
    label: String,
    value: String,
    color: Color,
    onClick: () -> Unit = {}
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color.copy(alpha = 0.7f)
            )
        }
    }
}

// ==================== Files changed ====================

@Composable
fun PrFileRow(
    file: PrFileChange,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FileStatusBadge(file.status)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = file.filename,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (file.previousFilename != null) {
                        Text(
                            text = "← ${file.previousFilename}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "+${file.additions}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF3FB950)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "-${file.deletions}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFF85149)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (expanded && !file.patch.isNullOrEmpty()) {
                PrDiffView(patch = file.patch!!)
            }
        }
    }
}

@Composable
fun FileStatusBadge(status: String) {
    val (letter, color) = when (status.lowercase()) {
        "added" -> "A" to Color(0xFF3FB950)
        "removed" -> "D" to Color(0xFFF85149)
        "renamed", "copied" -> "R" to Color(0xFF58A6FF)
        else -> "M" to Color(0xFFD29922)
    }
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = color.copy(alpha = 0.15f)
    ) {
        Text(
            text = letter,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun PrDiffView(patch: String) {
    val lines = remember(patch) { parseDiffPatch(patch) }
    Column(modifier = Modifier.fillMaxWidth()) {
        lines.forEach { (kind, line) ->
            val background = when (kind) {
                DiffLineKind.Added -> Color(0xFF3FB950).copy(alpha = 0.10f)
                DiffLineKind.Removed -> Color(0xFFF85149).copy(alpha = 0.10f)
                DiffLineKind.Hunk -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                DiffLineKind.Context -> Color.Transparent
            }
            val textColor = when (kind) {
                DiffLineKind.Hunk -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Text(
                text = line,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = textColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(background)
                    .padding(horizontal = 12.dp, vertical = 1.dp)
            )
        }
    }
}

// ==================== Comments ====================

@Composable
fun PrCommentCard(
    comment: IssueComment,
    owner: String,
    repo: String,
    branch: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val user = comment.user
                if (user != null && user.avatarUrl.isNotEmpty()) {
                    UserAvatar(avatarUrl = user.avatarUrl, size = 28)
                } else {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = user?.login ?: "ghost",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatRelativeTime(comment.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            MarkwonText(
                markdown = comment.body,
                owner = owner,
                repo = repo,
                branch = branch,
                hPadPx = 0,
                vPadPx = 0
            )
        }
    }
}

@Composable
fun LoadMoreSectionButton(
    loading: Boolean,
    onClick: () -> Unit,
    strings: com.kingzcheung.kithub.util.Strings,
    context: android.content.Context
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp))
        } else {
            TextButton(onClick = onClick) {
                Text(strings.getLoadMore(context))
            }
        }
    }
}

@Composable
private fun MergeMethodOption(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Row(
            modifier = Modifier
                .clickable(enabled = enabled, onClick = onClick)
                .alpha(if (enabled) 1f else 0.5f)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}