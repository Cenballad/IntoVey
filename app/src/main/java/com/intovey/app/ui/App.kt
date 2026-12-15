package com.intovey.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.intovey.app.ui.theme.Card
import com.intovey.app.ui.theme.Ink
import com.intovey.app.ui.theme.Motion
import com.intovey.app.ui.theme.TextPrimary
import com.intovey.app.ui.theme.WhisperTheme
import com.intovey.app.ui.theme.motionEnabled
import kotlinx.coroutines.launch

private const val SCREEN_CHAT = "chat"
private const val SCREEN_SETTINGS = "settings"
private const val SCREEN_PERSONA = "persona"
private const val SCREEN_MEMORY = "memory"

@Composable
fun ChatApp() {
    val vm: ChatViewModel = viewModel()

    val systemDark = isSystemInDarkTheme()
    val dark = when (vm.settings.themeMode) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }

    WhisperTheme(dark = dark) {
        val motion = motionEnabled()
        var screen by remember { mutableStateOf(SCREEN_CHAT) }
        var memoryFromSettings by remember { mutableStateOf(false) }

        val drawerState = rememberDrawerState(DrawerValue.Closed)
        val scope = rememberCoroutineScope()

        BackHandler(enabled = screen != SCREEN_CHAT) {
            screen = if (screen == SCREEN_MEMORY && memoryFromSettings) SCREEN_SETTINGS else SCREEN_CHAT
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            scrimColor = Color.Black.copy(alpha = 0.42f),
            drawerContent = {
                // 抽屉底板：当前角色壁纸重模糊（比聊天气泡更糊）+ 主题底色提亮，保证文字可读
                val drawerShape = DrawerGlassShape(40.dp)
                val drawerWallpaper = rememberBitmap(vm.settings.activePersona().wallpaper)
                val drawerBlur = rememberGlassBlur(drawerWallpaper, targetWidth = 72, radius = 5)
                ModalDrawerSheet(
                    modifier = Modifier.width(312.dp),
                    drawerShape = drawerShape,
                    drawerContainerColor = Color.Transparent,
                    drawerContentColor = TextPrimary,
                    drawerTonalElevation = 0.dp,
                ) {
                    // 上下各收一点，让抽屉像一块悬浮的圆角玻璃板，不顶满状态栏/导航栏
                    Box(modifier = Modifier.fillMaxSize().padding(top = 8.dp, bottom = 12.dp)) {
                        Box(modifier = Modifier.fillMaxSize().clip(drawerShape)) {
                            Box(modifier = Modifier.fillMaxSize().background(Ink))
                            if (drawerBlur != null) {
                                Image(
                                    bitmap = drawerBlur,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Card.copy(alpha = if (dark) 0.66f else 0.70f)),
                            )
                            DrawerContent(
                                vm = vm,
                                onClose = { scope.launch { drawerState.close() } },
                                onOpenSettings = {
                                    screen = SCREEN_SETTINGS
                                    scope.launch { drawerState.close() }
                                },
                            )
                        }
                    }
                }
            },
        ) {
            Crossfade(
                targetState = screen,
                animationSpec = tween(durationMillis = if (motion) Motion.Standard else 0),
                label = "screen",
            ) { target ->
                Box(modifier = Modifier.fillMaxSize().background(Ink)) {
                    when (target) {
                        SCREEN_SETTINGS -> SecondaryPageBackground(vm = vm, dark = dark) {
                            SettingsScreen(vm = vm, onBack = { screen = SCREEN_CHAT })
                        }
                        SCREEN_PERSONA -> SecondaryPageBackground(vm = vm, dark = dark) {
                            PersonaScreen(vm = vm, onBack = { screen = SCREEN_CHAT })
                        }
                        SCREEN_MEMORY -> SecondaryPageBackground(vm = vm, dark = dark) {
                            MemoryScreen(vm = vm, onBack = { screen = if (memoryFromSettings) SCREEN_SETTINGS else SCREEN_CHAT })
                        }
                        else -> ChatScreen(
                            vm = vm,
                            onOpenDrawer = { scope.launch { drawerState.open() } },
                            onOpenPersona = { screen = SCREEN_PERSONA },
                            onOpenMemory = {
                                memoryFromSettings = false
                                screen = SCREEN_MEMORY
                            },
                        )
                    }
                }
            }
        }
    }
}

/** 二级页面（设置 / 角色设置 / 上下文与压缩）统一底：当前角色壁纸重模糊 + 主题底色，和聊天页、抽屉呼应 */
@Composable
private fun SecondaryPageBackground(
    vm: ChatViewModel,
    dark: Boolean,
    content: @Composable () -> Unit,
) {
    val wallpaper = rememberBitmap(vm.settings.activePersona().wallpaper)
    val blurred = rememberGlassBlur(wallpaper, targetWidth = 72, radius = 5)
    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().background(Ink))
        if (blurred != null) {
            Image(
                bitmap = blurred,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Card.copy(alpha = if (dark) 0.72f else 0.78f)),
        )
        content()
    }
}

/**
 * 抽屉玻璃板的形状：左侧贴屏幕边是直角，右侧上下两个角用大半径 + 三次贝塞尔近似苹果的连续曲率圆角
 * （普通圆角是圆弧；这里把控制点往外拉长，边缘过渡更平顺饱满，接近手机的 R 角）。
 */
private class DrawerGlassShape(private val radius: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = minOf(with(density) { radius.toPx() }, size.width / 2f, size.height / 2f)
        // 控制点偏移量：0.38r 越小平滑段越长、越接近苹果 squircle；普通圆弧约为 0.447r
        val c = r * 0.38f
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width - r, 0f)
            cubicTo(size.width - c, 0f, size.width, c, size.width, r)
            lineTo(size.width, size.height - r)
            cubicTo(size.width, size.height - c, size.width - c, size.height, size.width - r, size.height)
            lineTo(0f, size.height)
            close()
        }
        return Outline.Generic(path)
    }
}
