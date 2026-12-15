package com.intovey.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.intovey.app.ui.theme.Accent
import com.intovey.app.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 自绘的离散档位滑条（思考档位 / 字体大小共用）。
 * 不用 Material3 Slider：它的轨道两端有内部内缩量（拿不到、也不等于拇指半径），
 * 导致拇指和外面的档位文字对不上；自绘后轨道几何完全由这里定义，标签按同一公式摆放。
 *
 * 拖动过程中就吸附：每跨过一档立刻落到那一档（带 110ms 动画 + 一次轻震），
 * 所以拇指总是停在刻度上，不会出现「停在两档中间」。
 */
@Composable
fun SteppedSlider(
    value: Float,
    maxIndex: Int,
    thumbHeight: Dp,
    interactionSource: MutableInteractionSource,
    onSnap: (Int) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lastIndex = maxIndex
    val thumbWidth = 6.dp
    val thumbWidthPx = with(LocalDensity.current) { thumbWidth.toPx() }
    var widthPx by remember { mutableIntStateOf(0) }
    // 颜色在这里取：Accent / TextSecondary 是 @Composable get，Canvas 的绘制 lambda 里取不到
    val trackColor = TextSecondary.copy(alpha = 0.20f)
    val activeColor = Accent
    val tickOn = Accent.copy(alpha = 0.55f)
    val tickOff = TextSecondary.copy(alpha = 0.35f)

    Canvas(
        modifier = modifier
            .height(40.dp)
            .onSizeChanged { widthPx = it.width }
            .pointerInput(widthPx, lastIndex) {
                if (widthPx <= 0 || lastIndex <= 0) return@pointerInput
                val span = (widthPx - thumbWidthPx).coerceAtLeast(1f)
                fun indexAt(x: Float): Int =
                    (((x - thumbWidthPx / 2f) / span).coerceIn(0f, 1f) * lastIndex).roundToInt()

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    interactionSource.tryEmit(PressInteraction.Press(down.position))
                    var last = indexAt(down.position.x)
                    onSnap(last)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.pressed) {
                            val idx = indexAt(change.position.x)
                            if (idx != last) {
                                last = idx
                                onSnap(idx)
                            }
                            change.consume()
                        } else {
                            interactionSource.tryEmit(PressInteraction.Release(PressInteraction.Press(change.position)))
                            onRelease()
                            break
                        }
                    }
                }
            },
    ) {
        val span = (size.width - thumbWidthPx).coerceAtLeast(1f)
        fun xOf(v: Float) = thumbWidthPx / 2f + (v.coerceIn(0f, lastIndex.toFloat()) / lastIndex) * span
        val cy = size.height / 2f
        // 16dp：和原来 Material3 Slider 的轨道一样粗，改细了看起来就是另一根条子
        val trackH = 16.dp.toPx()
        val radius = trackH / 2f
        val start = thumbWidthPx / 2f
        val end = start + span
        val thumbX = xOf(value)
        // 轨道与拇指之间留一段空隙（和设置页字体大小滑条一样是 6dp）
        val gap = 6.dp.toPx()
        val halfThumb = thumbWidthPx / 2f
        // 靠近拇指的一端是 2dp 小圆角矩形，外端仍是胶囊圆——对齐 M3 滑条的轨道造型
        val innerCorner = 2.dp.toPx()
        val outerRadius = CornerRadius(radius, radius)
        val innerRadius = CornerRadius(innerCorner, innerCorner)

        fun drawSegment(color: Color, left: Float, right: Float, outerOnLeft: Boolean) {
            if (right - left <= 0.5f) return
            val rect = RoundRect(
                left = left,
                top = cy - radius,
                right = right,
                bottom = cy + radius,
                topLeftCornerRadius = if (outerOnLeft) outerRadius else innerRadius,
                bottomLeftCornerRadius = if (outerOnLeft) outerRadius else innerRadius,
                topRightCornerRadius = if (outerOnLeft) innerRadius else outerRadius,
                bottomRightCornerRadius = if (outerOnLeft) innerRadius else outerRadius,
            )
            val path = Path().apply { addRoundRect(rect) }
            drawPath(path = path, color = color)
        }

        // 已选段（左段）
        val activeEnd = (thumbX - halfThumb - gap).coerceAtLeast(start)
        drawSegment(activeColor, start, activeEnd, outerOnLeft = true)
        // 未选段（右段）
        val inactiveStart = (thumbX + halfThumb + gap).coerceAtMost(end)
        drawSegment(trackColor, inactiveStart, end, outerOnLeft = false)
        // 中间刻度点（被拇指压住的那个跳过，避免点在拇指上）
        val dotR = 2.dp.toPx()
        for (i in 1 until lastIndex) {
            val x = xOf(i.toFloat())
            if (abs(x - thumbX) <= thumbWidthPx / 2f + dotR) continue
            drawCircle(
                color = if (i <= value) tickOn else tickOff,
                radius = dotR,
                center = Offset(x, cy),
            )
        }
        // 拇指
        val thPx = thumbHeight.toPx()
        drawRoundRect(
            color = activeColor,
            topLeft = Offset(thumbX - thumbWidthPx / 2f, cy - thPx / 2f),
            size = Size(thumbWidthPx, thPx),
            cornerRadius = CornerRadius(thumbWidthPx / 2f, thumbWidthPx / 2f),
        )
    }
}

/** 档位文字：中心按滑条同一套公式摆放，保证每个字正对着对应的刻度 */
@Composable
fun SteppedSliderLabels(
    labels: List<String>,
    currentIndex: Int,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val thumbWidthPx = with(LocalDensity.current) { 6.dp.roundToPx() }
    Layout(
        modifier = modifier,
        content = {
            labels.forEachIndexed { i, label ->
                Box(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onPick(i) }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        color = if (i == currentIndex) Accent else TextSecondary,
                        fontSize = 11.sp,
                    )
                }
            }
        },
    ) { measurables, constraints ->
        val w = constraints.maxWidth
        val span = (w - thumbWidthPx).toFloat().coerceAtLeast(1f)
        val placeables = measurables.map {
            it.measure(constraints.copy(minWidth = 0, minHeight = 0, maxWidth = constraints.maxWidth))
        }
        val height = placeables.maxOfOrNull { it.height } ?: 0
        layout(w, height) {
            placeables.forEachIndexed { i, p ->
                val center = thumbWidthPx / 2f + span * i / (placeables.size - 1).coerceAtLeast(1)
                p.place(x = (center - p.width / 2f).roundToInt(), y = 0)
            }
        }
    }
}
