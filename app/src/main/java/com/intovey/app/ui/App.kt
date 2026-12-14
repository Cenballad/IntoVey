package com.intovey.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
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
                ModalDrawerSheet(
                    modifier = Modifier.width(312.dp),
                    drawerContainerColor = Ink,
                    drawerContentColor = TextPrimary,
                ) {
                    DrawerContent(
                        vm = vm,
                        onClose = { scope.launch { drawerState.close() } },
                        onOpenSettings = {
                            screen = SCREEN_SETTINGS
                            scope.launch { drawerState.close() }
                        },
                    )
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
                        SCREEN_SETTINGS -> SettingsScreen(
                            vm = vm,
                            onBack = { screen = SCREEN_CHAT },
                        )
                        SCREEN_PERSONA -> PersonaScreen(
                            vm = vm,
                            onBack = { screen = SCREEN_CHAT },
                        )
                        SCREEN_MEMORY -> MemoryScreen(
                            vm = vm,
                            onBack = { screen = if (memoryFromSettings) SCREEN_SETTINGS else SCREEN_CHAT },
                        )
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
