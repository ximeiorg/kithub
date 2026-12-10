package com.kingzcheung.kithub.presentation.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop

/** 展开态：状态栏之下的大标题区高度。页面列表顶部内边距据此避让。 */
val GlassTopBarExpandedHeight: Dp = 104.dp

/** 吸附态：状态栏之下的迷你条高度（标题与操作同一行）。 */
val GlassTopBarCollapsedHeight: Dp = 56.dp

/** 栏下沿羽化高度：模糊在这段里淡出，避免栏底出现硬切边。 */
private val TopBarFeather: Dp = 20.dp

/** 羽化段之下的透明留白：吸收 backdrop 模糊在节点下沿的亮边。 */
private val TopBarFadeMargin: Dp = 16.dp

/** 大标题 / 迷你标题字号 */
private val ExpandedTitleSize = 32f
private val CollapsedTitleSize = 20f

/**
 * 可折叠玻璃顶栏：行为同 Xime 设置首页的可吸附大标题（滚动收缩 → 吸附在状态栏下方 → 下滑回弹），
 * 材质是 HarmonyOS 那套沉浸渐变模糊（未滚动时完全透明，内容滚到栏下才逐渐显现；
 * 栏面顶部完全不透明、向下淡出，栏底不出现硬切边，模糊背景垫在下面）。
 *
 * 标题与操作放在同一行（贴合 HarmonyOS 标题栏形态），随折叠一起上移并缩小字号：
 * 展开 32sp 大标题 + 右侧图标，吸附后缩成 20sp 迷你标题并钉在状态栏下方。
 *
 * 需置于根 Box 的 BoxScope 中调用（modifier 传入 align），
 * 列表侧需连接 [TopAppBarScrollBehavior.nestedScrollConnection]。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollapsingGlassTopBar(
    modifier: Modifier = Modifier,
    backdrop: Backdrop?,
    scrollBehavior: TopAppBarScrollBehavior,
    title: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val density = LocalDensity.current
    val statusHeight = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    // 折叠位移上限由本栏自己决定（没有 M3 的布局帮我们算）：展开比吸附多出的那一段
    val extraPx = with(density) { (GlassTopBarExpandedHeight - GlassTopBarCollapsedHeight).toPx() }
    SideEffect { scrollBehavior.state.heightOffsetLimit = -extraPx }

    val collapseOffset = with(density) { scrollBehavior.state.heightOffset.toDp() }
    val barHeight = (GlassTopBarExpandedHeight + collapseOffset)
        .coerceIn(GlassTopBarCollapsedHeight, GlassTopBarExpandedHeight)
    val stripHeight = statusHeight + barHeight
    // 未滚动时栏面全透明；滚动后随折叠比例渐显，吸附时为完整材质
    val materialFraction = scrollBehavior.state.collapsedFraction
    // 标题字号随折叠线性收小
    val titleSize = ExpandedTitleSize + (CollapsedTitleSize - ExpandedTitleSize) * materialFraction
    val titleStyle = MaterialTheme.typography.headlineSmall.copy(
        fontSize = titleSize.sp,
        fontWeight = FontWeight.SemiBold
    )

    // 容器比栏面多出一条羽化高度：栏底之外还要留出模糊淡出的空间（父级固定高度会把子级夹到同样高）
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(stripHeight + TopBarFeather + TopBarFadeMargin)
    ) {
        if (materialFraction > 0f) {
            // 父级负责下沿羽化（蒙版要在玻璃画完之后再叠），子级只画模糊 + 表面渐变
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .graphicsLayer { alpha = materialFraction }
                    .immersiveEdgeFade(barHeight = stripHeight)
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
        // 标题行在「状态栏之下的栏面」里垂直居中：上下留白对称，吸附后整行随栏一起上移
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
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompositionLocalProvider(
                    LocalTextStyle provides titleStyle,
                    LocalContentColor provides MaterialTheme.colorScheme.onSurface
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) { title() }
                    actions()
                }
            }
        }
    }
}
