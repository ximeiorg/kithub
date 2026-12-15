package com.kingzcheung.kithub.presentation.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.kingzcheung.kithub.presentation.ui.components.ImmersiveTopBar
import com.kingzcheung.kithub.presentation.ui.components.MarkwonText
import com.kingzcheung.kithub.presentation.ui.components.UserAvatar
import com.kingzcheung.kithub.presentation.ui.components.formatRelativeTime
import com.kingzcheung.kithub.presentation.ui.components.immersiveTopBarContentPadding
import com.kingzcheung.kithub.presentation.ui.components.rememberGlassLayerBackdrop
import com.kingzcheung.kithub.presentation.ui.components.rememberImmersiveMaterialFraction
import com.kingzcheung.kithub.presentation.viewmodel.ReleaseDetailViewModel
import com.kingzcheung.kithub.util.Strings
import com.kyant.backdrop.backdrops.layerBackdrop

/**
 * 单个 Release 详情页：通知点击（Release 类）与仓库 Release 列表共用的落地页。
 * 顶栏右侧提供「浏览器打开」逃生口（网页端 /releases/tag/{tag}）。
 */
@Composable
fun ReleaseDetailScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: ReleaseDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val strings = LocalStrings.current

    val listState = rememberLazyListState()
    val listBackdrop = rememberGlassLayerBackdrop(MaterialTheme.colorScheme.background)
    val materialFraction = rememberImmersiveMaterialFraction(listState)
    val barPadding = immersiveTopBarContentPadding()

    var bodyExpanded by rememberSaveable { mutableStateOf(false) }

    val release = state.release
    val isLongBody = release != null && !release.body.isNullOrEmpty() &&
        (release.body.length > 400 || release.body.count { it == '\n' } >= 8)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when {
            release == null && state.loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            release == null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Outlined.NewReleases,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = state.error ?: strings.getNoResults(context),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.refresh() }) {
                            Text(strings.getRefresh(context))
                        }
                    }
                }
            }

            else -> {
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
                    item {
                        ReleaseDetailHeaderCard(release = release, strings = strings, context = context)
                    }

                    if (!release.body.isNullOrEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    MarkwonText(
                                        markdown = release.body,
                                        owner = state.owner,
                                        repo = state.repo,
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
                            }
                        }
                    }

                    if (release.assets.isNotEmpty()) {
                        item {
                            Text(
                                text = strings.getAssetsFormat(context, release.assets.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                release.assets.forEach { asset ->
                                    AssetItem(asset = asset)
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
            title = { Text(release?.tagName ?: "") },
            actions = {
                if (release != null) {
                    IconButton(onClick = { openUrl(context, release.htmlUrl) }) {
                        Icon(
                            Icons.Default.OpenInBrowser,
                            contentDescription = strings.getOpenInBrowser(context)
                        )
                    }
                }
                IconButton(onClick = { viewModel.refresh() }) {
                    Icon(Icons.Default.Refresh, contentDescription = strings.getRefresh(context))
                }
            }
        )
    }
}

@Composable
private fun ReleaseDetailHeaderCard(
    release: Release,
    strings: Strings,
    context: Context
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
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
            UserAvatar(avatarUrl = release.author.avatarUrl, size = 40)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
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
                if (release.name?.let { it != release.tagName } == true) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = release.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = release.author.login,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = release.publishedAt?.let { formatRelativeTime(it) } ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}