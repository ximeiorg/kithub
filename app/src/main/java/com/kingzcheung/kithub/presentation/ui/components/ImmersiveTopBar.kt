package com.kingzcheung.kithub.presentation.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop

/** 羽化段高度：材质在栏底之外淡出，避免硬切边 */
private val ImmersiveFeather: Dp = 20.dp

/** 羽化段之下的透明留白，吸收 backdrop 模糊在节点下沿的亮边 */
private val ImmersiveFadeMargin: Dp = 16.dp

/**
 * 迷你沉浸顶栏（详情页用）：工具栏内容只有返回/操作，材质与首页顶栏同一套——
 * 未滚动时完全透明，内容滚到栏下后按 [materialFraction] 渐显渐变模糊（上沿不透明、下沿淡出）。
 *
 * 需与 [immersiveTopBarContentPadding] 配套：列表顶部内边距留出栏高，内容才能在栏下滚动。
 */
@Composable
fun ImmersiveTopBar(
    modifier: Modifier = Modifier,
    backdrop: Backdrop?,
    materialFraction: Float,
    navigationIcon: @Composable () -> Unit = {},
    title: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val density = LocalDensity.current
    val statusHeight = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val stripHeight = statusHeight + GlassTopBarCollapsedHeight

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(stripHeight + ImmersiveFeather + ImmersiveFadeMargin)
    ) {
        if (materialFraction > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .graphicsLayer { alpha = materialFraction }
                    .immersiveEdgeFade(
                        barHeight = stripHeight,
                        feather = ImmersiveFeather,
                        margin = ImmersiveFadeMargin
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .immersiveBarGlass(
                            backdrop = backdrop,
                            tint = MaterialTheme.colorScheme.surface,
                            barHeight = stripHeight
                        )
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .height(stripHeight)
                .padding(top = statusHeight)
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth()
                    .height(GlassTopBarCollapsedHeight)
                    .padding(start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                navigationIcon()
                if (title != null) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) { title() }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                actions()
            }
        }
    }
}

/** 列表顶部内边距：让首屏内容落在沉浸顶栏下方（滚动时仍会钻到栏下）。 */
@Composable
fun immersiveTopBarContentPadding(): PaddingValues {
    val density = LocalDensity.current
    val statusHeight = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    return PaddingValues(top = statusHeight + GlassTopBarCollapsedHeight)
}

/**
 * 由列表滚动位置换算材质显现比例：滚动不足一栏高时按比例渐显，滚过一屏后保持完全显现。
 * 仅当首项是页头时才按偏移量渐显（首项滚出后恒为 1）。
 */
@Composable
fun rememberImmersiveMaterialFraction(
    listState: LazyListState,
    range: Dp = GlassTopBarCollapsedHeight
): Float {
    val density = LocalDensity.current
    val rangePx = with(density) { range.toPx() }
    val fraction by remember(listState, rangePx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / rangePx).coerceIn(0f, 1f)
            }
        }
    }
    return fraction
}
