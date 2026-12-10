package com.kingzcheung.kithub.presentation.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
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
 * 液态玻璃条（顶栏/底栏）。
 *
 * - Android 12+：vibrancy + blur（+ lens 折射，需 Android 13+ 且 shape 最小圆角 >= 折射高度）
 * - Android 12 以下或 backdrop 为 null：退化为半透明实色，保证可读性
 *
 * @param backdrop 采样来源，须为内容层（不含玻璃条自身）的 LayerBackdrop
 * @param shape 玻璃区域形状；使用 lens 时最小圆角必须 >= 折射高度
 * @param tint 玻璃表面颜色（一般用 surface，自动适配深浅色主题）
 * @param tintAlpha 表面不透明度，越高越可读
 * @param lensEnabled 是否启用折射；顶栏（圆角为 0）应关闭
 * @param gradientSurface 顶栏表面用垂直渐变：顶部（状态栏处）不透明、向下渐隐（整体仍有模糊）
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
                // 顶栏：顶部不透明、向下渐隐，保证状态栏/标题可读
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            tint.copy(alpha = (tintAlpha + 0.2f).coerceAtMost(1f)),
                            tint.copy(alpha = tintAlpha * 0.3f)
                        )
                    )
                )
            } else {
                drawRect(tint.copy(alpha = tintAlpha))
            }
        }
    )
}