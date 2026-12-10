package com.kingzcheung.kithub.presentation.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.kingzcheung.kithub.LocalStrings
import com.kingzcheung.kithub.domain.model.WorkflowRun
import com.kingzcheung.kithub.domain.model.WorkflowRunConclusion
import com.kingzcheung.kithub.domain.model.WorkflowRunStatus
import com.kingzcheung.kithub.presentation.ui.components.ImmersiveTopBar
import com.kingzcheung.kithub.presentation.ui.components.immersiveTopBarContentPadding
import com.kingzcheung.kithub.presentation.ui.components.rememberGlassLayerBackdrop
import com.kingzcheung.kithub.presentation.ui.components.rememberImmersiveMaterialFraction
import com.kingzcheung.kithub.presentation.viewmodel.WorkflowRunsListViewModel
import com.kyant.backdrop.backdrops.layerBackdrop

@Composable
fun WorkflowRunsListScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: WorkflowRunsListViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val strings = LocalStrings.current
    var showFilterMenu by remember { mutableStateOf(false) }

    // 沉浸式顶栏：内容铺到状态栏下，滚动时栏面渐显渐变模糊（同首页/仓库页）
    val listState = rememberLazyListState()
    val listBackdrop = rememberGlassLayerBackdrop(MaterialTheme.colorScheme.background)
    val materialFraction = rememberImmersiveMaterialFraction(listState)
    val barPadding = immersiveTopBarContentPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (state.loading && state.workflowRuns.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (state.workflowRuns.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.History,
                        contentDescription = strings.getNoResults(context),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = context.getString(com.kingzcheung.kithub.R.string.no_workflow_runs),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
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
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.totalCount > 0) {
                    item {
                        val filterText = when (state.statusFilter) {
                            "completed" -> strings.getCompletedFilter(context)
                            "in_progress" -> strings.getRunningFilter(context)
                            "queued" -> strings.getQueuedFilter(context)
                            null -> strings.getTotalFilter(context)
                            else -> state.statusFilter
                        }
                        Text(
                            text = strings.getRunFormat(context, state.totalCount).replace("%d", "${state.totalCount}") + " $filterText",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }
                
                items(
                    items = state.workflowRuns,
                    key = { it.id }
                ) { run ->
                    WorkflowRunCard(run = run, strings = strings, context = context)
                }
                
                if (state.hasMore) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.loading) {
                                CircularProgressIndicator()
                            } else {
                                Button(onClick = { viewModel.loadMore() }) {
                                    Text(strings.getLoadMore(context))
                                }
                            }
                        }
                    }
                }
            }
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
                Text(
                    text = state.workflowName.ifEmpty { strings.getWorkflowRuns(context) },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            actions = {
                IconButton(onClick = { showFilterMenu = true }) {
                    Icon(Icons.Default.FilterList, contentDescription = strings.getFilter(context))
                }
                DropdownMenu(
                    expanded = showFilterMenu,
                    onDismissRequest = { showFilterMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(context.getString(com.kingzcheung.kithub.R.string.all)) },
                        onClick = {
                            viewModel.setStatusFilter(null)
                            showFilterMenu = false
                        },
                        leadingIcon = {
                            if (state.statusFilter == null) {
                                Icon(Icons.Default.Check, contentDescription = null)
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.getCompletedFilter(context)) },
                        onClick = {
                            viewModel.setStatusFilter("completed")
                            showFilterMenu = false
                        },
                        leadingIcon = {
                            if (state.statusFilter == "completed") {
                                Icon(Icons.Default.Check, contentDescription = null)
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.getRunningFilter(context)) },
                        onClick = {
                            viewModel.setStatusFilter("in_progress")
                            showFilterMenu = false
                        },
                        leadingIcon = {
                            if (state.statusFilter == "in_progress") {
                                Icon(Icons.Default.Check, contentDescription = null)
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.getQueuedFilter(context)) },
                        onClick = {
                            viewModel.setStatusFilter("queued")
                            showFilterMenu = false
                        },
                        leadingIcon = {
                            if (state.statusFilter == "queued") {
                                Icon(Icons.Default.Check, contentDescription = null)
                            }
                        }
                    )
                }
                IconButton(onClick = { viewModel.refresh() }) {
                    Icon(Icons.Default.Refresh, contentDescription = strings.getRefresh(context))
                }
            }
        )
    }
}

@Composable
fun WorkflowRunCard(
    run: WorkflowRun,
    strings: com.kingzcheung.kithub.util.Strings,
    context: android.content.Context,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusIcon(
                            status = run.status,
                            conclusion = run.conclusion,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "#${run.runNumber}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    Text(
                        text = run.displayTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = run.event,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        
                        // 分支胶囊：带 git 分支图标（同 GitHub）
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.AltRoute,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = run.headBranch,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.width(8.dp))
                ConclusionBadge(
                    conclusion = run.conclusion,
                    status = run.status,
                    strings = strings,
                    context = context
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                run.triggeringActor?.let { actor ->
                    Icon(
                        Icons.Outlined.Person,
                        contentDescription = "Triggered by",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                    Text(
                        text = actor.login,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                }
                
                Icon(
                    Icons.Outlined.Schedule,
                    contentDescription = "Created",
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
                Text(
                    text = formatRelativeTime(run.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                // 已完成的运行显示耗时（同 GitHub）
                val duration = formatRunDuration(run)
                if (duration != null) {
                    Spacer(modifier = Modifier.width(16.dp))
                    Icon(
                        Icons.Outlined.HourglassEmpty,
                        contentDescription = "Duration",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                    Text(
                        text = duration,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** 运行耗时：runStartedAt → updatedAt，未完成或解析失败返回 null */
fun formatRunDuration(run: WorkflowRun): String? {
    if (run.status != WorkflowRunStatus.COMPLETED || run.runStartedAt.isEmpty()) return null
    val formats = listOf(
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX"
    )
    fun parse(s: String): Long? {
        for (f in formats) {
            try {
                return java.text.SimpleDateFormat(f, java.util.Locale.getDefault()).parse(s)?.time
            } catch (_: Exception) {
            }
        }
        return null
    }
    val start = parse(run.runStartedAt) ?: return null
    val end = parse(run.updatedAt) ?: return null
    val seconds = ((end - start) / 1000).coerceAtLeast(0)
    if (seconds == 0L) return null
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return when {
        hours > 0 -> "${hours}h ${minutes}m"
        minutes > 0 -> "${minutes}m ${secs}s"
        else -> "${secs}s"
    }
}

@Composable
fun StatusIcon(
    status: WorkflowRunStatus,
    conclusion: WorkflowRunConclusion?,
    modifier: Modifier = Modifier
) {
    // 同 GitHub 的语义色：成功绿、失败红、进行中黄、取消/跳过灰（亮/暗两套）
    val dark = isSystemInDarkTheme()
    val (icon, color) = when {
        status == WorkflowRunStatus.IN_PROGRESS ->
            Icons.Default.PlayCircleFilled to if (dark) Color(0xFFD29922) else Color(0xFFBF8700)
        status == WorkflowRunStatus.QUEUED ->
            Icons.Default.Schedule to MaterialTheme.colorScheme.onSurfaceVariant
        status == WorkflowRunStatus.WAITING || status == WorkflowRunStatus.PENDING || status == WorkflowRunStatus.REQUESTED ->
            Icons.Default.HourglassEmpty to MaterialTheme.colorScheme.onSurfaceVariant
        conclusion == WorkflowRunConclusion.SUCCESS ->
            Icons.Default.CheckCircle to if (dark) Color(0xFF3FB950) else Color(0xFF2EA043)
        conclusion == WorkflowRunConclusion.FAILURE || conclusion == WorkflowRunConclusion.TIMED_OUT ->
            Icons.Default.Error to if (dark) Color(0xFFF85149) else Color(0xFFCF222E)
        conclusion == WorkflowRunConclusion.CANCELLED ->
            Icons.Default.Cancel to MaterialTheme.colorScheme.onSurfaceVariant
        conclusion == WorkflowRunConclusion.SKIPPED ->
            Icons.Default.SkipNext to MaterialTheme.colorScheme.onSurfaceVariant
        else ->
            Icons.Default.Circle to MaterialTheme.colorScheme.onSurfaceVariant
    }
    
    Icon(
        imageVector = icon,
        contentDescription = "Status",
        tint = color,
        modifier = modifier
    )
}

@Composable
fun ConclusionBadge(
    conclusion: WorkflowRunConclusion?,
    status: WorkflowRunStatus,
    strings: com.kingzcheung.kithub.util.Strings,
    context: android.content.Context
) {
    val dark = isSystemInDarkTheme()
    val (text, backgroundColor, textColor) = when {
        status == WorkflowRunStatus.IN_PROGRESS ->
            Triple(strings.getRunningFilter(context),
                if (dark) Color(0xFF34290E) else Color(0xFFFFF1CC),
                if (dark) Color(0xFFD29922) else Color(0xFFBF8700))
        status == WorkflowRunStatus.QUEUED ->
            Triple(strings.getQueuedFilter(context), MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
        status == WorkflowRunStatus.WAITING || status == WorkflowRunStatus.PENDING || status == WorkflowRunStatus.REQUESTED ->
            Triple(strings.getQueuedFilter(context), MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
        conclusion == WorkflowRunConclusion.SUCCESS ->
            Triple(context.getString(com.kingzcheung.kithub.R.string.success),
                if (dark) Color(0xFF12261E) else Color(0xFFDCF2E2),
                if (dark) Color(0xFF3FB950) else Color(0xFF1A7F37))
        conclusion == WorkflowRunConclusion.FAILURE ->
            Triple(context.getString(com.kingzcheung.kithub.R.string.failed),
                if (dark) Color(0xFF31161A) else Color(0xFFFFE3E3),
                if (dark) Color(0xFFF85149) else Color(0xFFD1242F))
        conclusion == WorkflowRunConclusion.CANCELLED ->
            Triple(context.getString(com.kingzcheung.kithub.R.string.cancelled), MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
        conclusion == WorkflowRunConclusion.TIMED_OUT ->
            Triple(context.getString(com.kingzcheung.kithub.R.string.timed_out),
                if (dark) Color(0xFF31161A) else Color(0xFFFFE3E3),
                if (dark) Color(0xFFF85149) else Color(0xFFD1242F))
        conclusion == WorkflowRunConclusion.SKIPPED ->
            Triple(context.getString(com.kingzcheung.kithub.R.string.skipped), MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
        else ->
            Triple(strings.getUnknown(context), MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
    }
    
    Surface(
        shape = MaterialTheme.shapes.small,
        color = backgroundColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

fun formatRelativeTime(dateString: String): String {
    return try {
        val inputFormats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX"
        )
        
        for (format in inputFormats) {
            try {
                val sdf = java.text.SimpleDateFormat(format, java.util.Locale.getDefault())
                val date = sdf.parse(dateString)
                val now = java.util.Date()
                val diffMs = now.time - (date?.time ?: now.time)
                val diffMinutes = diffMs / (60 * 1000)
                val diffHours = diffMinutes / 60
                val diffDays = diffHours / 24
                
                return when {
                    diffMinutes < 1 -> "just now"
                    diffMinutes < 60 -> "${diffMinutes}m ago"
                    diffHours < 24 -> "${diffHours}h ago"
                    diffDays < 7 -> "${diffDays}d ago"
                    else -> {
                        val outputSdf = java.text.SimpleDateFormat("MMM dd", java.util.Locale.getDefault())
                        outputSdf.format(date ?: now)
                    }
                }
            } catch (e: Exception) {
                continue
            }
        }
        
        dateString.substring(0, 10)
    } catch (e: Exception) {
        dateString.substring(0, 10.coerceAtMost(dateString.length))
    }
}