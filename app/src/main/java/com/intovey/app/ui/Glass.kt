package com.intovey.app.ui

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 聊天气泡 / 输入框 / 思考卡片的毛玻璃底。
 * 壁纸是静态图，所以预先把它缩小后做三次盒式模糊（近似高斯），
 * 每个控件再按自己在屏幕上的位置，把对应那一块模糊壁纸 + 原来的遮罩层画在自己形状里，
 * 上面再叠自己的底色（透明度由设置页控制）。效果是真正的背景模糊，不是白色蒙层。
 */
data class GlassBackdrop(
    val image: ImageBitmap,
    val containerSize: IntSize,
    val background: Color,
    val wallpaperAlpha: Float,
    val scrim: Color,
)

val LocalGlassBackdrop = compositionLocalOf<GlassBackdrop?> { null }

/** 生成指定强度的高斯模糊图（抽屉等需要更高模糊度的地方用；[targetWidth] 越小、[radius] 越大越糊） */
@Composable
fun rememberGlassBlur(source: ImageBitmap?, targetWidth: Int = 128, radius: Int = 7): ImageBitmap? {
    val blurred by produceState<ImageBitmap?>(
        initialValue = null,
        source,
        targetWidth,
        radius,
    ) {
        val src = source
        value = if (src == null) {
            null
        } else {
            withContext(Dispatchers.Default) {
                runCatching { makeBlurred(src, targetWidth, radius) }.getOrNull()
            }
        }
    }
    return blurred
}

/** 壁纸/容器尺寸变化时在后台重新生成模糊图，期间返回 null（退化成普通半透明底） */
@Composable
fun rememberBlurredBackdrop(source: ImageBitmap?, containerSize: IntSize): ImageBitmap? {
    val blurred by produceState<ImageBitmap?>(
        initialValue = null,
        source,
        containerSize,
    ) {
        val src = source
        if (src == null || containerSize.width <= 0 || containerSize.height <= 0) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.Default) { runCatching { makeBlurred(src) }.getOrNull() }
    }
    return blurred
}

/**
 * 浮层卡片：把 [sceneLayer] 里录到的当前聊天画面实时模糊后裁进卡片形状里，再叠 [tint] 底色。
 * 用在模型选择这种浮在聊天界面上的面板，背后能实时看到模糊的聊天内容，而不是一块纯色窗口。
 */
@Composable
fun FrostedScenePanel(
    sceneLayer: GraphicsLayer,
    shape: Shape,
    tint: Color,
    alpha: Float,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 26.dp,
    content: @Composable () -> Unit,
) {
    val position = remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    val radiusPx = with(density) { blurRadius.toPx() }
    val a = alpha.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .clip(shape)
            .onGloballyPositioned { coords ->
                val p = coords.positionInRoot()
                if (position.value != p) position.value = p
            },
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    if (Build.VERSION.SDK_INT >= 31) {
                        renderEffect = BlurEffect(radiusPx, radiusPx, TileMode.Clamp)
                    }
                }
                .drawBehind {
                    val pos = position.value
                    withTransform({ translate(-pos.x, -pos.y) }) {
                        drawLayer(sceneLayer)
                    }
                },
        )
        Box(Modifier.matchParentSize().background(tint.copy(alpha = a)))
        content()
    }
}

/** 给控件加「模糊壁纸 + 半透明底色」的背景，并裁剪成 [shape] */
@Composable
fun Modifier.glassSurface(shape: Shape, tint: Color, alpha: Float): Modifier {
    val backdrop = LocalGlassBackdrop.current
    val position = remember { mutableStateOf(Offset.Zero) }
    val a = alpha.coerceIn(0f, 1f)
    return this
        .clip(shape)
        .onGloballyPositioned { coords ->
            val p = coords.positionInRoot()
            if (position.value != p) position.value = p
        }
        .drawBehind {
            val bd = backdrop
            if (bd != null) {
                val cw = bd.containerSize.width.toFloat()
                val ch = bd.containerSize.height.toFloat()
                val iw = bd.image.width.toFloat()
                val ih = bd.image.height.toFloat()
                if (cw > 0f && ch > 0f && iw > 0f && ih > 0f) {
                    // 和聊天页壁纸一样 ContentScale.Crop 铺满全屏
                    val scale = max(cw / iw, ch / ih)
                    val dw = iw * scale
                    val dh = ih * scale
                    val dx = (cw - dw) / 2f
                    val dy = (ch - dh) / 2f
                    val pos = position.value
                    withTransform({ translate(-pos.x, -pos.y) }) {
                        drawRect(color = bd.background, size = Size(cw, ch))
                        drawImage(
                            image = bd.image,
                            dstOffset = IntOffset(dx.roundToInt(), dy.roundToInt()),
                            dstSize = IntSize(dw.roundToInt(), dh.roundToInt()),
                            alpha = bd.wallpaperAlpha,
                            filterQuality = FilterQuality.Low,
                        )
                        drawRect(color = bd.scrim, size = Size(cw, ch))
                    }
                }
            }
            drawRect(color = tint.copy(alpha = a), size = size)
        }
}

/**
 * 聊天页顶部功能栏的「渐进高斯模糊」。
 * 把被录进 [sceneLayer] 的整个场景（壁纸 + 遮罩 + 滚动中的消息）在顶部区域重新画出来：
 * 强、中、弱三层模糊叠在一起，各自用平滑的垂直渐变遮罩向下淡出，
 * 于是消息往上滑进功能栏时是渐渐变模糊、滑进去，而不是被一刀切掉。
 * [headerHeightPx] 是整个功能栏高度（含状态栏）；
 * 模糊从 [fadeStartPx] 开始向下淡出，到 [fadeEndPx] 完全消失（底边就是模糊区域的下沿）。
 */
@Composable
fun TopGlassBlur(
    sceneLayer: GraphicsLayer,
    headerHeightPx: Int,
    fadeStartPx: Float,
    fadeEndPx: Float,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val zonePx = fadeEndPx
    if (zonePx <= 1f || headerHeightPx <= 0) return
    val density = LocalDensity.current
    val zoneDp = with(density) { zonePx.toDp() }
    val t0 = fadeStartPx.coerceIn(0f, zonePx - 1f)
    val span = zonePx - t0
    val strongEnd = t0 + 0.50f * span
    val mediumStart = t0 + 0.22f * span
    val mediumEnd = t0 + 0.78f * span
    val weakStart = t0 + 0.45f * span
    val strongRadius = with(density) { 14.dp.toPx() }
    val mediumRadius = with(density) { 7.dp.toPx() }
    val weakRadius = with(density) { 2.5.dp.toPx() }

    Box(modifier = modifier.height(zoneDp)) {
        // 弱模糊垫底：覆盖到淡出区下部再淡出（半径很小，淡出时几乎不会有「重影」）
        MaskedBlurLayer(
            sceneLayer = sceneLayer,
            radiusPx = weakRadius,
            stops = fadeOutStops(weakStart / zonePx, 1f),
            modifier = Modifier.fillMaxSize(),
        )
        // 中等模糊：和强模糊的淡出区交叠，向下平滑过渡到弱模糊
        MaskedBlurLayer(
            sceneLayer = sceneLayer,
            radiusPx = mediumRadius,
            stops = fadeOutStops(mediumStart / zonePx, mediumEnd / zonePx),
            modifier = Modifier.fillMaxSize(),
        )
        // 强模糊：覆盖功能栏主体，在 fadeStart 之后用 smoothstep 曲线淡出
        MaskedBlurLayer(
            sceneLayer = sceneLayer,
            radiusPx = strongRadius,
            stops = fadeOutStops(t0 / zonePx, strongEnd / zonePx),
            modifier = Modifier.fillMaxSize(),
        )
        // 很淡的底色：保证功能栏文字/图标看得清，又保持通透；同样用平滑曲线向下渐隐
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val stops = ArrayList<Pair<Float, Color>>()
                    stops.add(0f to tint.copy(alpha = 0.22f))
                    stops.add((t0 / zonePx) to tint.copy(alpha = 0.13f))
                    val steps = 10
                    for (i in 1..steps) {
                        val t = i / steps.toFloat()
                        val s = t * t * (3f - 2f * t)
                        val y = (t0 + (zonePx - t0) * t) / zonePx
                        stops.add(y to tint.copy(alpha = 0.13f * (1f - s)))
                    }
                    stops.add(1f to Color.Transparent)
                    drawRect(brush = Brush.verticalGradient(colorStops = stops.toTypedArray()))
                },
        )
    }
}

/**
 * 生成「1 一直保持到 [fadeStart]，然后在 [fadeEnd] 前按 smoothstep 曲线降到 0」的遮罩渐变。
 * 用多段中间色标做成曲线而不是直线，避免遮罩的斜率在某处突然拐弯产生分界线。
 */
private fun fadeOutStops(fadeStart: Float, fadeEnd: Float, steps: Int = 10): Array<Pair<Float, Color>> {
    val start = fadeStart.coerceIn(0f, 0.999f)
    val end = fadeEnd.coerceIn(start + 0.001f, 1f)
    val list = ArrayList<Pair<Float, Color>>(steps + 3)
    if (start > 0.0005f) list.add(0f to Color.Black)
    list.add(start to Color.Black)
    for (i in 1..steps) {
        val t = i / steps.toFloat()
        val s = t * t * (3f - 2f * t)
        val y = start + (end - start) * t
        list.add(y to Color.Black.copy(alpha = 1f - s))
    }
    if (end < 0.999f) list.add(1f to Color.Transparent)
    return list.toTypedArray()
}

@Composable
private fun MaskedBlurLayer(
    sceneLayer: GraphicsLayer,
    radiusPx: Float,
    stops: Array<Pair<Float, Color>>,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(colorStops = stops),
                    blendMode = BlendMode.DstIn,
                )
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (Build.VERSION.SDK_INT >= 31) {
                        renderEffect = BlurEffect(radiusPx, radiusPx, TileMode.Clamp)
                    }
                }
                .drawBehind { drawLayer(sceneLayer) },
        )
    }
}

private fun makeBlurred(source: ImageBitmap, targetWidth: Int = 128, radius: Int = 7): ImageBitmap? {
    val src = source.asAndroidBitmap()
    if (src.width <= 0 || src.height <= 0) return null
    // 缩到 targetWidth 宽再模糊：够柔和、开销极小，放大时双线性插值自然过渡
    val tw = targetWidth.coerceAtMost(src.width).coerceAtLeast(1)
    val th = (tw.toFloat() * src.height / src.width).roundToInt().coerceAtLeast(1)
    val small = Bitmap.createScaledBitmap(src, tw, th, true) ?: return null
    val pixels = IntArray(tw * th)
    small.getPixels(pixels, 0, tw, 0, 0, tw, th)
    if (small !== src) small.recycle()
    repeat(3) {
        boxPass(pixels, tw, th, radius, horizontal = true)
        boxPass(pixels, tw, th, radius, horizontal = false)
    }
    val out = Bitmap.createBitmap(tw, th, Bitmap.Config.ARGB_8888)
    out.setPixels(pixels, 0, tw, 0, 0, tw, th)
    return out.asImageBitmap()
}

/** 原地做一遍水平或垂直盒式模糊（边缘取最近像素，结果 O(n·r) 但图只有一百多像素宽） */
private fun boxPass(pixels: IntArray, w: Int, h: Int, radius: Int, horizontal: Boolean) {
    val src = pixels.copyOf()
    val length = if (horizontal) w else h
    val lines = if (horizontal) h else w
    val window = radius * 2 + 1
    for (line in 0 until lines) {
        for (i in 0 until length) {
            var a = 0
            var r = 0
            var g = 0
            var b = 0
            for (k in -radius..radius) {
                val j = (i + k).coerceIn(0, length - 1)
                val idx = if (horizontal) line * w + j else j * w + line
                val c = src[idx]
                a += (c ushr 24) and 0xFF
                r += (c ushr 16) and 0xFF
                g += (c ushr 8) and 0xFF
                b += c and 0xFF
            }
            val out = ((a / window) shl 24) or ((r / window) shl 16) or ((g / window) shl 8) or (b / window)
            pixels[if (horizontal) line * w + i else i * w + line] = out
        }
    }
}
