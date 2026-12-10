package com.kingzcheung.kithub.presentation.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.kingzcheung.kithub.LocalStrings
import com.kingzcheung.kithub.domain.model.Release
import com.kingzcheung.kithub.domain.model.ReleaseAsset
import com.kingzcheung.kithub.presentation.ui.components.ImmersiveTopBar
import com.kingzcheung.kithub.presentation.ui.components.MarkwonText
import com.kingzcheung.kithub.presentation.ui.components.UserAvatar
import com.kingzcheung.kithub.presentation.ui.components.formatRelativeTime
import com.kingzcheung.kithub.presentation.ui.components.formatFileSize
import com.kingzcheung.kithub.presentation.ui.components.immersiveTopBarContentPadding
import com.kingzcheung.kithub.presentation.ui.components.rememberGlassLayerBackdrop
import com.kingzcheung.kithub.presentation.ui.components.rememberImmersiveMaterialFraction
import com.kingzcheung.kithub.presentation.viewmodel.ReleasesListViewModel
import com.kyant.backdrop.backdrops.layerBackdrop

@Composable
fun ReleasesListScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: ReleasesListViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val strings = LocalStrings.current

    // 沉浸式顶栏：内容铺到状态栏下，滚动时栏面渐显渐变模糊
    val listState = rememberLazyListState()
    val listBackdrop = rememberGlassLayerBackdrop(MaterialTheme.colorScheme.background)
    val materialFraction = rememberImmersiveMaterialFraction(listState)
    val barPadding = immersiveTopBarContentPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (state.loading && state.releases.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (state.releases.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Outlined.NewReleases,
                        contentDescription = strings.getNoResults(context),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = strings.getNoReleasesFound(context),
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
                items(
                    items = state.releases,
                    key = { it.id }
                ) { release ->
                    ReleaseCard(
                        release = release,
                        owner = state.owner,
                        repo = state.repo,
                        strings = strings,
                        context = context
                    )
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
            title = { Text(strings.getReleases(context)) },
            actions = {
                IconButton(onClick = { viewModel.refresh() }) {
                    Icon(Icons.Default.Refresh, contentDescription = strings.getRefresh(context))
                }
            }
        )
    }
}

@Composable
fun ReleaseCard(
    release: Release,
    owner: String,
    repo: String,
    modifier: Modifier = Modifier,
    strings: com.kingzcheung.kithub.util.Strings,
    context: android.content.Context
) {
    var bodyExpanded by rememberSaveable(release.id) { mutableStateOf(false) }
    var assetsExpanded by rememberSaveable(release.id) { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UserAvatar(
                    avatarUrl = release.author.avatarUrl,
                    size = 32
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = release.tagName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (release.prerelease) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                            ) {
                                Text(
                                    text = strings.getPreRelease(context),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (release.draft) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Text(
                                    text = strings.getDraftLabel(context),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = release.author.login,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = release.publishedAt?.let { formatRelativeTime(it) } ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
            
            release.name?.let { name ->
                if (name != release.tagName) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            
            if (!release.body.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                // 正文按 Markdown 渲染，长文默认折叠到 8 行
                val isLongBody = release.body.length > 400 || release.body.count { it == '\n' } >= 8
                MarkwonText(
                    markdown = release.body,
                    owner = owner,
                    repo = repo,
                    branch = release.targetCommitish.ifBlank { "main" },
                    maxLines = if (bodyExpanded || !isLongBody) null else 8,
                    hPadPx = 0,
                    vPadPx = 0
                )
                if (isLongBody) {
                    TextButton(
                        onClick = { bodyExpanded = !bodyExpanded },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = if (bodyExpanded) strings.getCollapseBody(context) else strings.getExpandBody(context),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
            
            if (release.assets.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = strings.getAssetsFormat(context, release.assets.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                val collapsed = release.assets.size > COLLAPSED_ASSET_COUNT && !assetsExpanded
                val visibleAssets = if (collapsed) release.assets.take(COLLAPSED_ASSET_COUNT) else release.assets
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    visibleAssets.forEach { asset ->
                        AssetItem(asset = asset)
                    }
                }
                if (collapsed) {
                    TextButton(
                        onClick = { assetsExpanded = true },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = strings.getShowAllAssets(context, release.assets.size),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

private const val COLLAPSED_ASSET_COUNT = 6

@Composable
fun AssetItem(
    asset: ReleaseAsset,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(asset.browserDownloadUrl))
                context.startActivity(intent)
            },
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = assetIconFor(asset.name),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = asset.name,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (asset.downloadCount > 0) {
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = "${asset.downloadCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = formatFileSize(asset.size),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** 按扩展名选图标，让附件列表一眼可分类型 */
private fun assetIconFor(name: String): androidx.compose.ui.graphics.vector.ImageVector {
    val lower = name.lowercase()
    return when {
        lower.endsWith(".apk") || lower.endsWith(".aab") -> Icons.Outlined.Android
        lower.endsWith(".zip") || lower.endsWith(".xip") || lower.endsWith(".tar") ||
            lower.endsWith(".gz") || lower.endsWith(".rar") || lower.endsWith(".7z") -> Icons.Outlined.FolderZip
        lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") ||
            lower.endsWith(".gif") || lower.endsWith(".webp") || lower.endsWith(".svg") -> Icons.Outlined.Image
        else -> Icons.Outlined.InsertDriveFile
    }
}