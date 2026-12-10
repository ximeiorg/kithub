package com.kingzcheung.kithub.presentation.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

/**
 * 创建一个绘制背景色 + 内容的 LayerBackdrop。
 *
 * 注意：backdrop 只应记录"被玻璃条覆盖的滚动内容"，玻璃条节点本身必须放在
 * 该 layerBackdrop 子树之外（兄弟节点），否则形成自引用循环，
 * 会在 RenderThread 上触发 SIGSEGV（见 backdrop 库 FAQ）。
 */
@Composable
fun rememberGlassLayerBackdrop(backgroundColor: Color): LayerBackdrop =
    rememberLayerBackdrop {
        drawRect(backgroundColor)
        drawContent()
    }

/**
 * 液态玻璃条（底栏）。
 *
 * - Android 12+：vibrancy + blur（+ lens 折射，需 Android 13+ 且 shape 最小圆角 >= 折射高度）
 * - Android 12 以下或 backdrop 为 null：退化为半透明实色，保证可读性
 *
 * @param backdrop 采样来源，须为内容层（不含玻璃条自身）的 LayerBackdrop
 * @param shape 玻璃区域形状；使用 lens 时最小圆角必须 >= 折射高度
 * @param tint 玻璃表面颜色（一般用 surface，自动适配深浅色主题）
 * @param tintAlpha 表面不透明度，越高越可读
 * @param lensEnabled 是否启用折射；顶栏（圆角为 0）应关闭
 * @param gradientSurface 表面用垂直渐变：顶部（状态栏处）较实、向下全透明
 */
@Composable
fun Modifier.glassBar(
    backdrop: Backdrop?,
    shape: () -> Shape = { RoundedCornerShape(0.dp) },
    tint: Color = MaterialTheme.colorScheme.surface,
    tintAlpha: Float = 0.55f,
    blurRadius: Dp = 24.dp,
    lensEnabled: Boolean = true,
    gradientSurface: Boolean = false,
): Modifier {
    val density = LocalDensity.current
    val supportsBlur = backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    if (!supportsBlur) {
        // 旧系统退化：半透明实色，保持布局与可读性
        return this.background(tint.copy(alpha = 0.95f))
    }
    val supportsLens = lensEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    return this.drawBackdrop(
        backdrop = backdrop!!,
        shape = shape,
        effects = {
            vibrancy()
            with(density) {
                blur(blurRadius.toPx())
                if (supportsLens) {
                    lens(16f.dp.toPx(), 32f.dp.toPx())
                }
            }
        },
        onDrawSurface = {
            if (gradientSurface) {
                // 顶栏：顶部不透明、向下全透明，保证状态栏/标题可读
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            tint.copy(alpha = (tintAlpha + 0.2f).coerceAtMost(1f)),
                            Color.Transparent
                        )
                    )
                )
            } else {
                drawRect(tint.copy(alpha = tintAlpha))
            }
        }
    )
}

/**
 * 沉浸渐变模糊顶栏材质（对应 HarmonyOS 顶栏的 IMMERSIVE_GRADIENT_BLUR）：
 *
 * - 整条栏面都是模糊背景，内容滚到栏下就被糊住；
 * - 栏面表面按「上沿完全不透明 → 下沿完全透明」的垂直渐变叠加，所以栏内越往下越透。
 *
 * 下沿的羽化淡出由 [immersiveEdgeFade] 施加在父级上完成（模糊本身也要淡，才不会有硬切边）。
 *
 * @param barHeight 栏面高度（含状态栏）；表面渐变到这条线的下沿刚好全透明
 */
@Composable
fun Modifier.immersiveBarGlass(
    backdrop: Backdrop?,
    tint: Color = MaterialTheme.colorScheme.surface,
    barHeight: Dp,
    tintAlpha: Float = 1f,
    blurRadius: Dp = 24.dp,
): Modifier {
    val density = LocalDensity.current
    val supportsBlur = backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    if (!supportsBlur) {
        // 旧系统退化：只用垂直渐变实色，保证标题可读
        return this.background(
            Brush.verticalGradient(
                colors = listOf(tint.copy(alpha = (tintAlpha + 0.2f).coerceAtMost(1f)), Color.Transparent)
            )
        )
    }
    val barPx = with(density) { barHeight.toPx() }
    return this.drawBackdrop(
        backdrop = backdrop!!,
        shape = { RoundedCornerShape(0.dp) },
        effects = {
            vibrancy()
            with(density) { blur(blurRadius.toPx()) }
        },
        onDrawSurface = {
            val end = (barPx / size.height).coerceIn(0f, 1f)
            drawRect(
                brush = Brush.verticalGradient(
                    0f to tint.copy(alpha = tintAlpha),
                    end to Color.Transparent
                )
            )
        }
    )
}

/**
 * 让子级玻璃面在栏下沿之外羽化淡出：模糊与表面一起按垂直蒙版削淡，越往下越淡、直到完全消失。
 *
 * 必须套在**父级**上（蒙版在子级画完之后再叠加），直接加在玻璃节点自身会被 backdrop 的绘制顺序绕过，
 * 在节点下沿留下一条亮线。同时多留一段 [margin] 透明留白，把 backdrop 模糊在节点边界的亮边藏进全透明区。
 *
 * @param barHeight 栏面高度（含状态栏）：这条线以下开始羽化
 * @param feather 羽化高度
 * @param margin 羽化段之下的透明留白
 */
@Composable
fun Modifier.immersiveEdgeFade(
    barHeight: Dp,
    feather: Dp = 20.dp,
    margin: Dp = 16.dp,
): Modifier {
    val density = LocalDensity.current
    val barPx = with(density) { barHeight.toPx() }
    val featherPx = with(density) { feather.toPx() }
    val marginPx = with(density) { margin.toPx() }
    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val start = (barPx / size.height).coerceIn(0f, 1f)
            val end = ((barPx + featherPx) / size.height).coerceIn(0f, 1f)
            val tail = ((barPx + featherPx + marginPx) / size.height).coerceIn(0f, 1f)
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.Black,
                    start to Color.Black,
                    end to Color.Transparent,
                    tail to Color.Transparent,
                    1f to Color.Transparent
                ),
                blendMode = BlendMode.DstIn
            )
        }
}
