package com.kingzcheung.kithub.presentation.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallSplit
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.kingzcheung.kithub.LocalStrings
import com.kingzcheung.kithub.domain.model.Event
import com.kingzcheung.kithub.domain.model.Repository
import com.kingzcheung.kithub.domain.model.EventType
import com.kingzcheung.kithub.presentation.ui.components.RepositoryCard
import com.kingzcheung.kithub.presentation.ui.components.CollapsingGlassTopBar
import com.kingzcheung.kithub.presentation.ui.components.GlassTopBarExpandedHeight
import com.kingzcheung.kithub.presentation.ui.components.rememberGlassLayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kingzcheung.kithub.presentation.ui.components.formatRelativeTime
import com.kingzcheung.kithub.presentation.viewmodel.HomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToRepository: (String, String) -> Unit,
    onNavigateToUser: (String) -> Unit,
    onNavigateToIssues: () -> Unit,
    onNavigateToPullRequests: () -> Unit,
    onNavigateToSearch: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val pullToRefreshState = rememberPullToRefreshState()
    var isRefreshing by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val strings = LocalStrings.current
    val density = LocalDensity.current
    val navBarBottom = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    val listBackdrop = rememberGlassLayerBackdrop(MaterialTheme.colorScheme.background)
    
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            viewModel.refresh()
        }
    }
    
    LaunchedEffect(state.loading) {
        if (!state.loading) {
            isRefreshing = false
        }
    }
    
    val topBarHeight = with(density) { WindowInsets.statusBars.getTop(density).toDp() } + GlassTopBarExpandedHeight
    val topAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Box(Modifier.fillMaxSize()) {
        if (state.loading && state.events.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topBarHeight),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { isRefreshing = true },
                state = pullToRefreshState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 0.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(listBackdrop)
                        .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        top = topBarHeight,
                        end = 16.dp,
                        bottom = 96.dp + navBarBottom
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        QuickAccessSection(
                            onNavigateToIssues = onNavigateToIssues,
                            onNavigateToPullRequests = onNavigateToPullRequests,
                            context = context,
                            strings = strings
                        )
                    }
                    
                    if (state.repos.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = strings.getYourRepositories(context),
                                icon = Icons.Outlined.Folder,
                                count = state.repos.size
                            )
                        }
                        items(
                            items = state.repos.take(5),
                            key = { "repo_${it.id}_${it.name}" }
                        ) { repo ->
                            RepositoryCard(
                                repo = repo,
                                onClick = { onNavigateToRepository(repo.owner.login, repo.name) }
                            )
                        }
                    }
                    
                    if (state.starred.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = strings.getStarred(context),
                                icon = Icons.Outlined.Star,
                                count = state.starred.size
                            )
                        }
                        items(
                            items = state.starred.take(5),
                            key = { "starred_${it.id}_${it.name}" }
                        ) { repo ->
                            RepositoryCard(
                                repo = repo,
                                onClick = { onNavigateToRepository(repo.owner.login, repo.name) }
                            )
                        }
                    }
                    
                    if (state.events.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = strings.getRecentActivity(context),
                                icon = Icons.Outlined.Notifications,
                                count = state.events.size
                            )
                        }
                        items(
                            items = state.events,
                            key = { "event_${it.id}_${it.createdAt}" }
                        ) { event ->
                            EventCard(
                                event = event,
                                onRepoClick = {
                                    val repoName = event.repo?.name
                                    if (repoName != null) {
                                        val parts = repoName.split("/")
                                        if (parts.size == 2) {
                                            onNavigateToRepository(parts[0], parts[1])
                                        }
                                    }
                                },
                                onUserClick = {
                                    event.actor?.login?.let { login ->
                                        onNavigateToUser(login)
                                    }
                                },
                                context = context,
                                strings = strings
                            )
                        }
                    }
                    
                    if (state.orgs.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = strings.getOrganizations(context),
                                icon = Icons.Outlined.Groups,
                                count = state.orgs.size
                            )
                        }
                        items(
                            items = state.orgs,
                            key = { "org_${it.id}_${it.login}" }
                        ) { org ->
                            OrganizationCard(
                                org = org,
                                onClick = { onNavigateToUser(org.login) }
                            )
                        }
                    }
                }
            }
        }

        // 可折叠大标题玻璃顶栏：下滑时大标题区收缩、紧凑条吸附顶部
        CollapsingGlassTopBar(
            modifier = Modifier.align(Alignment.TopStart),
            backdrop = listBackdrop,
            scrollBehavior = topAppBarScrollBehavior,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    state.user?.let { user ->
                        AsyncImage(
                            model = user.avatarUrl,
                            contentDescription = user.login,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val displayName = user.name?.takeIf { it.isNotBlank() && it != user.login }
                        if (displayName != null) {
                            // 两行：昵称为主，用户名为辅；昵称为空或与用户名相同时只显一行
                            Column {
                                Text(
                                    text = displayName,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = user.login,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Text(
                                text = user.login,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            },
            actions = {
                IconButton(onClick = onNavigateToSearch) {
                    Icon(Icons.Default.Search, contentDescription = strings.getSearch(context))
                }
            }
        )
    }
}

@Composable
fun QuickAccessSection(
    onNavigateToIssues: () -> Unit,
    onNavigateToPullRequests: () -> Unit,
    context: android.content.Context,
    strings: com.kingzcheung.kithub.util.Strings
) {
    Column {
        Text(
            text = strings.getQuickAccess(context),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickAccessCard(
                modifier = Modifier.weight(1f),
                title = strings.getIssues(context),
                icon = Icons.Outlined.BugReport,
                color = MaterialTheme.colorScheme.error,
                onClick = onNavigateToIssues
            )
            QuickAccessCard(
                modifier = Modifier.weight(1f),
                title = strings.getPulls(context),
                icon = Icons.AutoMirrored.Outlined.CallSplit,
                color = MaterialTheme.colorScheme.primary,
                onClick = onNavigateToPullRequests
            )
        }
    }
}

@Composable
fun QuickAccessCard(
    modifier: Modifier = Modifier,
    title: String,
    icon: ImageVector,
    color: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier,
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.1f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = color,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = color
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    icon: ImageVector,
    count: Int
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "($count)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun EventCard(
    event: Event,
    onRepoClick: () -> Unit,
    onUserClick: () -> Unit,
    modifier: Modifier = Modifier,
    context: android.content.Context,
    strings: com.kingzcheung.kithub.util.Strings
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        onClick = onRepoClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                event.actor?.let { actor ->
                    AsyncImage(
                        model = actor.avatarUrl,
                        contentDescription = actor.login,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onUserClick),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = actor.login,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable(onClick = onUserClick)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = getEventActionText(event.type, context, strings),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            event.repo?.let { repo ->
                Text(
                    text = repo.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Text(
                text = formatRelativeTime(event.createdAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun OrganizationCard(
    org: com.kingzcheung.kithub.domain.model.UserBrief,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = org.avatarUrl,
                contentDescription = org.login,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = org.login,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = org.type,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

fun getEventActionText(type: EventType, context: android.content.Context, strings: com.kingzcheung.kithub.util.Strings): String {
    return when (type) {
        EventType.PushEvent -> strings.getPushedTo(context)
        EventType.PullRequestEvent -> strings.getOpenedPrIn(context)
        EventType.IssuesEvent -> strings.getOpenedIssueIn(context)
        EventType.WatchEvent -> strings.getStarredRepo(context)
        EventType.ForkEvent -> strings.getForked(context)
        EventType.CreateEvent -> strings.getCreated(context)
        EventType.DeleteEvent -> strings.getDeleted(context)
        EventType.ReleaseEvent -> strings.getReleased(context)
        EventType.IssueCommentEvent -> strings.getCommentedOn(context)
        EventType.CommitCommentEvent -> strings.getCommentedOnCommitIn(context)
        EventType.PullRequestReviewEvent -> strings.getReviewedPrIn(context)
        EventType.PullRequestReviewCommentEvent -> strings.getCommentedOnPrIn(context)
        else -> strings.getActedOn(context)
    }
}