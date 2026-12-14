package com.intovey.app.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext

/** 动效时长；遵循系统「动画时长缩放」，关了动画就变成 0。 */
object Motion {
    const val Quick = 140
    const val Standard = 220
    const val Slow = 360

    fun quick(enabled: Boolean = true) = tween<Float>(durationMillis = if (enabled) Quick else 0)
    fun standard(enabled: Boolean = true) = tween<Float>(durationMillis = if (enabled) Standard else 0)
}

/** 系统关掉动画（开发者选项/无障碍里的「移除动画」）时返回 false */
@Composable
fun motionEnabled(): Boolean {
    val context = LocalContext.current
    val scale = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
    }
    return scale > 0f
}

/**
 * 按下时轻微缩小，松手回弹。用 spring 让它有手感，而不是线性缩放。
 * 只给低频操作使用（发送、弹窗按钮、图标按钮）；高频的列表滚动不加。
 *
 * 注意：这里自己监听指针，不要去读 clickable 的 interactionSource——
 * clickable 内部会建一个独立的 source，外面拿不到，之前那版其实从来没触发过。
 */
fun Modifier.pressFeedback(enabled: Boolean = true, scaleDown: Float = 0.94f): Modifier = composed {
    val motion = motionEnabled()
    var pressed by remember { mutableStateOf(false) }
    val animated by animateFloatAsState(
        targetValue = if (pressed && enabled && motion) scaleDown else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "press",
    )
    this
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                pressed = true
                waitForUpOrCancellation()
                pressed = false
            }
        }
        .graphicsLayer {
            scaleX = animated
            scaleY = animated
        }
}
