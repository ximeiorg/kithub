package com.kingzcheung.kithub.presentation.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.kingzcheung.kithub.LocalStrings
import com.kingzcheung.kithub.presentation.ui.components.ImmersiveTopBar
import com.kingzcheung.kithub.presentation.ui.components.immersiveTopBarContentPadding
import com.kingzcheung.kithub.presentation.ui.components.rememberGlassLayerBackdrop
import com.kingzcheung.kithub.presentation.ui.components.rememberImmersiveMaterialFraction
import com.kingzcheung.kithub.presentation.viewmodel.PrFilesViewModel
import com.kyant.backdrop.backdrops.layerBackdrop

/**
 * PR 变更文件独立页（stat 卡进入）：复用 PR 详情页的 [PrFileRow] 行与展开 diff。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrFilesScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: PrFilesViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val strings = LocalStrings.current

    val listState = rememberLazyListState()
    val listBackdrop = rememberGlassLayerBackdrop(MaterialTheme.colorScheme.background)
    val materialFraction = rememberImmersiveMaterialFraction(listState)
    var expandedFiles by rememberSaveable { mutableStateOf<List<String>>(mutableListOf()) }
    val barPadding = immersiveTopBarContentPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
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
            if (state.loading && state.files.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            if (state.error != null && state.files.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = state.error!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.loadFiles() }) {
                            Text(strings.getRetry(context))
                        }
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

            if (state.hasMore) {
                item {
                    LoadMoreSectionButton(
                        loading = state.loading,
                        onClick = { viewModel.loadMoreFiles() },
                        strings = strings,
                        context = context
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        ImmersiveTopBar(
            modifier = Modifier.align(Alignment.TopStart),
            backdrop = listBackdrop,
            materialFraction = materialFraction,
            navigationIcon = {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        Icons.Default.ArrowBackIosNew,
                        contentDescription = strings.getBack(context)
                    )
                }
            },
            title = {
                Text(
                    text = "${strings.getFilesChanged(context)} · ${state.files.size}",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        )
    }
}