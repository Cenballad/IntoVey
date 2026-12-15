package com.intovey.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Search
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import kotlin.math.abs
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.window.Dialog
import com.intovey.app.core.model.Message
import com.intovey.app.core.model.THINKING_LEVELS
import com.intovey.app.core.model.fontSp
import com.intovey.app.core.model.thinkingLabel
import com.intovey.app.ui.theme.Accent
import com.intovey.app.ui.theme.Card
import com.intovey.app.ui.theme.ErrorTint
import com.intovey.app.ui.theme.Ink
import com.intovey.app.ui.theme.Motion
import com.intovey.app.ui.theme.OnAccent
import com.intovey.app.ui.theme.TextPrimary
import com.intovey.app.ui.theme.TextSecondary
import com.intovey.app.ui.theme.motionEnabled
import com.intovey.app.ui.theme.UserBubble
import com.intovey.app.ui.theme.pressFeedback
import kotlinx.coroutines.flow.distinctUntilChanged
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val timeFmt = SimpleDateFormat("MM-dd HH:mm", Locale.CHINA)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatScreen(
    vm: ChatViewModel,
    onOpenDrawer: () -> Unit,
    onOpenPersona: () -> Unit,
    onOpenMemory: () -> Unit,
) {
    val settings = vm.settings
    val persona = vm.activePersona
    val conversation = vm.activeConversation
    val wallpaper = rememberBitmap(persona.wallpaper)

    var editing by remember { mutableStateOf<Message?>(null) }
    var deleting by remember { mutableStateOf<Message?>(null) }
    var showModelPicker by remember { mutableStateOf(false) }
    var showThinkingPicker by remember { mutableStateOf(false) }
    var selectMode by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showSearch by remember { mutableStateOf(false) }
    var showScrollButtons by remember { mutableStateOf(false) }
    // 键盘还开着时点了「思考 / 模型」：先等键盘收完再弹面板，否则键盘会闪一下
    var pendingPanel by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val bodyFont = fontSp(settings.fontStep).sp
    val focusManager = LocalFocusManager.current

    BackHandler(enabled = selectMode) {
        selectMode = false
        selected = emptySet()
    }
    val listState = rememberLazyListState()
    val total = vm.messages.size + if (vm.isStreaming) 1 else 0
    val convId = vm.activeConversationId
    var lastConvId by remember { mutableStateOf("") }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collectLatest { scrolling ->
                if (scrolling) {
                    showScrollButtons = true
                } else {
                    delay(1500)
                    showScrollButtons = false
                }
            }
    }

    LaunchedEffect(total, vm.streamingText.length, convId) {
        if (total > 0) {
            val switched = convId != lastConvId
            lastConvId = convId
            // 切对话：直接落到最底部（几百条时做动画会卡死）；流式输出同理
            if (switched || vm.isStreaming) listState.scrollToItem(total - 1)
            else listState.animateScrollToItem(total - 1)
        }
    }

    // 键盘弹起时列表高度变小，必须重新贴底，否则最后几条会被输入框盖住
    var imeVisible by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    LaunchedEffect(Unit) {
        snapshotFlow { ime.getBottom(density) > 0 }
            .distinctUntilChanged()
            .collect { imeVisible = it }
    }
    LaunchedEffect(imeVisible) {
        val count = vm.messages.size + if (vm.isStreaming) 1 else 0
        if (imeVisible && count > 0) listState.scrollToItem(count - 1)
    }

    // 点了「思考 / 模型」而键盘还开着：等键盘真正收下去再弹面板。
    // 直接在键盘弹出时显示面板，键盘会先收、被面板顶回来、再收 —— 就是那个闪烁。
    fun openPanel(panel: String) {
        if (imeVisible) {
            pendingPanel = panel
            focusManager.clearFocus()
            scope.launch {
                // 等键盘「开始」收下去就够了，不必等它完全消失（那样会多等 200ms 左右）
                delay(160)
                if (pendingPanel == panel) {
                    pendingPanel = null
                    when (panel) {
                        "thinking" -> showThinkingPicker = true
                        "model" -> showModelPicker = true
                    }
                }
            }
        } else {
            focusManager.clearFocus()
            when (panel) {
                "thinking" -> showThinkingPicker = true
                "model" -> showModelPicker = true
            }
        }
    }

    LaunchedEffect(imeVisible, pendingPanel) {
        val panel = pendingPanel ?: return@LaunchedEffect
        if (!imeVisible) {
            pendingPanel = null
            when (panel) {
                "thinking" -> showThinkingPicker = true
                "model" -> showModelPicker = true
            }
        }
    }
    // 列表可视高度 / 底部浮层高度变化（键盘动画每一帧、灵感面板开关）后都重新贴底，避免停在半截
    var viewportHeight by remember { mutableIntStateOf(0) }
    var bottomBarHeightPx by remember { mutableIntStateOf(0) }
    LaunchedEffect(viewportHeight, bottomBarHeightPx) {
        val count = vm.messages.size + if (vm.isStreaming) 1 else 0
        if (viewportHeight > 0 && count > 0) listState.scrollToItem(count - 1)
    }

    // 毛玻璃：预先模糊当前壁纸，再按控件位置裁给输入框 / 气泡 / 思考卡片
    var chatRootSize by remember { mutableStateOf(IntSize.Zero) }
    val scrimAlpha = 0.30f + (1f - persona.wallpaperAlpha) * 0.35f
    val blurredWallpaper = rememberBlurredBackdrop(wallpaper, chatRootSize)
    val glassBackdrop = if (wallpaper != null && blurredWallpaper != null && chatRootSize.width > 0) {
        GlassBackdrop(
            image = blurredWallpaper,
            containerSize = chatRootSize,
            background = Ink,
            wallpaperAlpha = persona.wallpaperAlpha.coerceIn(0f, 1f),
            scrim = Ink.copy(alpha = scrimAlpha),
        )
    } else null

    // 顶部功能栏下面的场景会录进这个 layer，用来做「滑进功能栏时逐渐模糊」的过渡
    val sceneLayer = rememberGraphicsLayer()
    // 顶部功能栏总高度（含状态栏）；先给估算值，测量后实时更新
    val statusBarTop = WindowInsets.statusBars.getTop(density)
    var headerHeightPx by remember {
        mutableIntStateOf(with(density) { 50.dp.roundToPx() } + statusBarTop)
    }
    val headerHeightDp = with(density) { headerHeightPx.toDp() }
    val bottomBarHeightDp = with(density) { bottomBarHeightPx.toDp() }

    Box(modifier = Modifier.fillMaxSize().onSizeChanged { chatRootSize = it }) {
        // 可被顶部毛玻璃取样的场景层：背景 + 壁纸 + 消息列表 + 输入框
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Ink)
                .drawWithContent {
                    sceneLayer.record { this@drawWithContent.drawContent() }
                    drawContent()
                },
        ) {
        if (wallpaper != null) {
            Image(
                bitmap = wallpaper,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(persona.wallpaperAlpha.coerceIn(0f, 1f)),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Ink.copy(alpha = scrimAlpha)),
            )
        }

        CompositionLocalProvider(LocalGlassBackdrop provides glassBackdrop) {
            // 列表铺满整个屏幕高度：顶部钻到功能栏下面，底部钻到输入框浮层下面
            Column(
                modifier = Modifier.fillMaxSize(),
            ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { viewportHeight = it.height },
            ) {
                if (vm.messages.isEmpty() && !vm.isStreaming) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = headerHeightDp, bottom = bottomBarHeightDp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "发条消息，开始这段对话。",
                            color = TextSecondary,
                            fontSize = 13.sp,
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = headerHeightDp + 8.dp,
                            bottom = bottomBarHeightDp + 8.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.Bottom),
                    ) {
                        items(vm.messages, key = { it.id }) { msg ->
                            val isSelected = msg.id in selected
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (selectMode) {
                                            Modifier
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    if (isSelected) Accent.copy(alpha = 0.10f) else Color.Transparent,
                                                )
                                                .clickable {
                                                    selected = if (isSelected) selected - msg.id else selected + msg.id
                                                    if (selected.isEmpty()) selectMode = false
                                                }
                                        } else {
                                            Modifier.combinedClickable(
                                                onClick = {},
                                                onLongClick = {
                                                    selectMode = true
                                                    selected = setOf(msg.id)
                                                },
                                            )
                                        },
                                    )
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                if (selectMode) {
                                    Box(
                                        modifier = Modifier
                                            .padding(start = 2.dp, top = 40.dp)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) Accent else TextSecondary.copy(alpha = 0.22f),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isSelected) {
                                            Text("✓", color = OnAccent, fontSize = 11.sp)
                                        }
                                    }
                                    Spacer(Modifier.width(6.dp))
                                }
                                Box(Modifier.weight(1f)) {
                                    MessageEnter(active = msg.id == vm.lastAddedMessageId) { enterModifier ->
                                        MessageBlock(
                                            msg = msg,
                                            personaName = persona.name,
                                            personaAvatar = persona.avatar,
                                            userName = settings.userName,
                                            userAvatar = settings.userAvatar,
                                            onRegenerate = { vm.regenerate(msg.id) },
                                            onEdit = { editing = msg },
                                            onDelete = { deleting = msg },
                                            fontSize = bodyFont,
                                            bubbleAlpha = settings.bubbleAlpha,
                                            reasoningAlpha = settings.reasoningAlpha,
                                            showTools = !selectMode,
                                            modifier = enterModifier,
                                        )
                                    }
                                }
                            }
                        }
                        if (vm.isStreaming) {
                            item(key = "streaming") {
                                MessageBlock(
                                    msg = Message(
                                        id = 0,
                                        role = "assistant",
                                        text = vm.streamingText.ifEmpty { if (vm.streamingReasoning.isNotBlank()) "" else "…" },
                                        ts = 0,
                                        reasoning = vm.streamingReasoning,
                                    ),
                                    personaName = persona.name,
                                    personaAvatar = persona.avatar,
                                    userName = settings.userName,
                                    userAvatar = settings.userAvatar,
                                    showTools = false,
                                    reasoningStreaming = true,
                                    fontSize = bodyFont,
                                    bubbleAlpha = settings.bubbleAlpha,
                                    reasoningAlpha = settings.reasoningAlpha,
                                )
                            }
                        }
                    }
                }

                // 灵感面板开着时，点上方空白处即可退出（不压暗，只拦截点击）
                if (vm.inspirations.isNotEmpty() || vm.generatingInspirations) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                            ) { vm.cancelInspirations() },
                    )
                }

                // 滑动时出现的「回到顶部 / 底部」按钮，停手 1.5 秒后淡出
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 10.dp, bottom = bottomBarHeightDp + 10.dp),
                ) {
                    FadeInOut(visible = showScrollButtons) {
                        Column(
                            modifier = Modifier
                                .glassSurface(shape = RoundedCornerShape(18.dp), tint = Card, alpha = 0.55f)
                                .hairlineBorder(RoundedCornerShape(18.dp)),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            ScrollJumpButton(Icons.Outlined.KeyboardArrowUp, "回到顶部") {
                                scope.launch { listState.scrollToItem(0) }
                            }
                            Box(
                                Modifier
                                    .size(width = 20.dp, height = 1.dp)
                                    .background(TextSecondary.copy(alpha = 0.15f)),
                            )
                            ScrollJumpButton(Icons.Outlined.KeyboardArrowDown, "回到底部") {
                                val last = vm.messages.size + if (vm.isStreaming) 1 else 0
                                if (last > 0) scope.launch { listState.scrollToItem(last - 1) }
                            }
                        }
                    }
                }
            }
            } // Column（只负责列表区域）

            // 输入框 / 报错 / 灵感面板改成贴在底部的浮层：列表从它们下面滑过去，不再在输入框上方被硬切出一条线
            Box(Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .onSizeChanged { bottomBarHeightPx = it.height }
                        .navigationBarsPadding()
                        .imePadding(),
                ) {
                    if (vm.errorText != null) {
                        Text(
                            text = vm.errorText.orEmpty(),
                            color = ErrorTint,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp),
                        )
                    }

                    InputBar(
                        value = vm.draft,
                        onValueChange = { vm.updateDraft(it) },
                        tokens = vm.contextTokens,
                        presetName = settings.modelFor(conversation).label(),
                        thinking = conversation?.thinking ?: "auto",
                        surfaceAlpha = settings.inputAlpha,
                        inspiring = vm.generatingInspirations,
                        onOpenMemory = onOpenMemory,
                        onOpenModel = {
                            openPanel("model")
                        },
                        onOpenThinking = {
                            // 只是切换一行内联面板，不碰焦点、不收键盘
                            showThinkingPicker = !showThinkingPicker
                        },
                        onInspire = { vm.generateInspirations() },
                        onSend = {
                            if (vm.draft.isNotBlank()) vm.send(vm.draft)
                        },
                    )

                    // 灵感面板从输入框下方滑出来，收起时滑回去
                    PanelInOut(visible = vm.inspirations.isNotEmpty() || vm.generatingInspirations) {
                        InspirationPanel(
                            items = vm.inspirations,
                            generating = vm.generatingInspirations,
                            onEdit = { text ->
                                vm.updateDraft(text)
                                vm.clearInspirations()
                            },
                            onSend = { text -> vm.send(text) },
                            onRefresh = { vm.generateInspirations() },
                            onClose = { vm.cancelInspirations() },
                        )
                    }
                }
            }
        }
        } // 场景层结束

        // 顶部渐进模糊：功能栏区域整段模糊，下方羽化过渡，消息往上滑时逐渐变模糊
        TopGlassBlur(
            sceneLayer = sceneLayer,
            headerHeightPx = headerHeightPx,
            // 淡出区间主要落在功能栏内部：从栏底往上约 58dp 就慢慢开始变淡，底边仍只比按钮低约 12dp
            fadeStartPx = (headerHeightPx - with(density) { 58.dp.toPx() }).coerceAtLeast(0f),
            fadeEndPx = headerHeightPx + with(density) { 8.dp.toPx() },
            tint = Ink,
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
        )

        // 顶部功能栏浮在列表之上（列表从它下面滑过去）
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onSizeChanged { headerHeightPx = it.height }
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selectMode) {
                    Text(
                        text = "已选 ${selected.size} 条",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                    )
                    Text(
                        "删除",
                        color = ErrorTint,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = selected.isNotEmpty()) {
                                vm.deleteMessages(selected)
                                selectMode = false
                                selected = emptySet()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                    Text(
                        "取消",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                selectMode = false
                                selected = emptySet()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                } else {
                    IconButtonBox(Icons.Outlined.Menu, "对话列表", onOpenDrawer)
                    Column(Modifier.weight(1f).padding(start = 4.dp)) {
                        Text(
                            text = persona.name,
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = conversation?.title ?: "新的对话",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButtonBox(Icons.Outlined.Search, "搜索聊天记录") {
                        showSearch = true
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButtonBox(Icons.Outlined.Add, "新建对话") {
                        vm.createConversation(persona.id)
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButtonBox(Icons.Outlined.Edit, "角色设置", onOpenPersona)
                }
            }
        }

        if (showSearch) {
            ChatSearchOverlay(
                messages = vm.messages,
                onClose = { showSearch = false },
                onPick = { id ->
                    showSearch = false
                    val idx = vm.messages.indexOfFirst { it.id == id }
                    if (idx >= 0) scope.launch { listState.animateScrollToItem(idx) }
                },
            )
        }

        // 模型选择改成应用内浮层：卡片实时模糊背后的聊天画面，不再是独立窗口里的纯白底
        if (showModelPicker) {
            ModelPickerOverlay(
                vm = vm,
                sceneLayer = sceneLayer,
                onDismiss = { showModelPicker = false },
            )
        }
    }

    ThinkingSheet(
        visible = showThinkingPicker,
        current = conversation?.thinking ?: "auto",
        onPick = { level ->
            conversation?.let { vm.setConversationThinking(it.id, level) }
        },
        onDismiss = { showThinkingPicker = false },
    )

    editing?.let { msg ->
        EditMessageDialog(
            initial = msg.text,
            title = if (msg.role == "user") "编辑你的消息" else "编辑这条回复",
            confirmLabel = if (msg.role == "user") "保存并重发" else "保存",
            onDismiss = { editing = null },
            onSave = { text ->
                if (msg.role == "user") vm.editUserMessageAndResend(msg.id, text)
                else vm.editAssistantMessage(msg.id, text)
                editing = null
            },
        )
    }

    deleting?.let { msg ->
        Dialog(onDismissRequest = { deleting = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Ink)
                    .padding(18.dp),
            ) {
                Text("删除这条消息", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(10.dp))
                Text(
                    if (msg.role == "user") {
                        "删掉之后，这条不会再出现在上下文里；后面她回的内容会保留。"
                    } else {
                        "删掉之后，这条不会再出现在上下文里。"
                    },
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                )
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text(
                        "取消",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .clickable { deleting = null }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                    Text(
                        "删除",
                        color = ErrorTint,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clickable {
                                vm.deleteMessage(msg.id)
                                deleting = null
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThinkingSheet(
    visible: Boolean,
    current: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialIndex = THINKING_LEVELS.indexOfFirst { it.first == current }.coerceAtLeast(0)
    // 滑条逻辑档位（最后落盘的值）与滑条显示位置分开：
    // 松手/点轨道后用 Animatable 从当前位置滑到目标档位，拖动时则直接跟手。
    var targetIndex by remember { mutableIntStateOf(initialIndex) }
    val settle = remember { Animatable(initialIndex.toFloat()) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val motion = motionEnabled()
    val d = if (motion) 1 else 0
    val slideSpec = tween<Float>(durationMillis = 220 * d, easing = FastOutSlowInEasing)

    // 只在面板打开时对齐当前档位；不能跟着 current 变，否则松手落盘会打断滑动动画
    LaunchedEffect(visible) {
        if (visible) {
            val i = THINKING_LEVELS.indexOfFirst { it.first == current }.coerceAtLeast(0)
            targetIndex = i
            settle.snapTo(i.toFloat())
        }
    }
    // 拇指位置只由 settle 决定：拖动中每跨一档就吸附过去，所以不会出现「跟手但停在半档」
    val sliderValue = settle.value
    val levelIndex = sliderValue.roundToInt().coerceIn(0, THINKING_LEVELS.lastIndex)
    val level = THINKING_LEVELS[levelIndex]
    val thinkingLabels = remember { THINKING_LEVELS.map { it.second } }

    // 任何时候离开面板都要把当前档位落盘，否则滑完直接关会显示旧值
    val commit = {
        onPick(THINKING_LEVELS[targetIndex.coerceIn(0, THINKING_LEVELS.lastIndex)].first)
    }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val thumbHeight by animateDpAsState(
        targetValue = if (pressed) 36.dp else 28.dp,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 600f),
        label = "thumbHeight",
    )

    // 面板开着时返回键应该是「关面板」，不是退出页面（以前 ModalBottomSheet 自带这个行为）
    BackHandler(enabled = visible) {
        commit()
        onDismiss()
    }

    // 这是「应用内浮层」，不是新的窗口：不申请焦点、不改窗口 inset。
    // 用 ModalBottomSheet 时插入窗口的瞬间会把键盘顶回来，才有那一下闪烁。
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(160 * d)),
        exit = fadeOut(tween(140 * d)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.42f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    commit()
                    onDismiss()
                },
        ) {
            // 卡片铺满到屏幕最下沿，避免底部手势条位置镂空
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .animateEnterExit(
                        enter = slideInVertically(tween(220 * d)) { it / 2 },
                        exit = slideOutVertically(tween(180 * d)) { it / 2 },
                    )
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .background(Card)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // 内容容器吃 inset：键盘开着抬到键盘上方，关着抬到导航栏上方
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                        .padding(bottom = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 10.dp, bottom = 6.dp)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(TextSecondary.copy(alpha = 0.25f)),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Lightbulb,
                            contentDescription = null,
                            tint = Accent,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        AnimatedContent(
                            targetState = level,
                            transitionSpec = {
                                (fadeIn(tween(150)) + slideInVertically { it / 4 })
                                    .togetherWith(fadeOut(tween(90)))
                            },
                            label = "thinkingLabel",
                        ) { lv ->
                            Text(lv.second, color = Accent, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    AnimatedContent(
                        targetState = level,
                        transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(90))) },
                        label = "thinkingHint",
                    ) { lv ->
                        Text(lv.third, color = TextSecondary, fontSize = 13.sp)
                    }

                    Spacer(Modifier.height(18.dp))

                    // 滑条与下面的档位文字共用一套坐标：
                    // 拇指中心 = 3dp + 档位/4 × (可用宽 − 6dp)，标签中心按同一公式摆，
                    // 所以不会再出现「拇指和字对不上」的偏移。
                    fun snapTo(index: Int, duringDrag: Boolean) {
                        val clamped = index.coerceIn(0, THINKING_LEVELS.lastIndex)
                        targetIndex = clamped
                        scope.launch {
                            settle.animateTo(
                                clamped.toFloat(),
                                if (duringDrag) {
                                    tween(110, easing = FastOutSlowInEasing)
                                } else {
                                    slideSpec
                                },
                            )
                        }
                        if (duringDrag) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }

                    SteppedSlider(
                        value = sliderValue,
                        maxIndex = THINKING_LEVELS.lastIndex,
                        thumbHeight = thumbHeight,
                        interactionSource = interaction,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        onSnap = { snapTo(it, true) },
                        onRelease = {
                            onPick(THINKING_LEVELS[targetIndex].first)
                            scope.launch {
                                settle.animateTo(targetIndex.toFloat(), animationSpec = slideSpec)
                            }
                        },
                    )

                    Spacer(Modifier.height(2.dp))
                    SteppedSliderLabels(
                        labels = thinkingLabels,
                        currentIndex = levelIndex,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        onPick = { idx ->
                            targetIndex = idx
                            onPick(THINKING_LEVELS[idx].first)
                            scope.launch {
                                settle.animateTo(idx.toFloat(), animationSpec = slideSpec)
                            }
                            onDismiss()
                        },
                    )
                }
            }
        }
    }
}


@Composable
private fun ModelPickerOverlay(
    vm: ChatViewModel,
    sceneLayer: GraphicsLayer,
    onDismiss: () -> Unit,
) {
    val settings = vm.settings
    val conversation = vm.activeConversation
    val currentId = conversation?.presetId.orEmpty()
    BackHandler { onDismiss() }
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.38f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onDismiss() },
        contentAlignment = Alignment.Center,
    ) {
        FrostedScenePanel(
            sceneLayer = sceneLayer,
            shape = shape,
            tint = Card,
            alpha = 0.68f,
            blurRadius = 26.dp,
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .hairlineBorder(shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
            ) {
                Text(
                    "这个对话用哪个模型",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
                )
                ModelOptionRow(
                    title = "跟随全局",
                    subtitle = "当前默认：" + settings.activeModel().label(),
                    selected = currentId.isBlank(),
                    onClick = {
                        conversation?.let { vm.setConversationPreset(it.id, "") }
                        onDismiss()
                    },
                )
                settings.providers.forEach { provider ->
                    Text(
                        provider.label(),
                        color = TextSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 2.dp),
                    )
                    provider.models.forEach { model ->
                        ModelOptionRow(
                            title = model.label(),
                            subtitle = model.modelId,
                            selected = currentId == model.id,
                            onClick = {
                                conversation?.let { vm.setConversationPreset(it.id, model.id) }
                                onDismiss()
                            },
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onDismiss() }
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                ) {
                    Text("取消", color = TextSecondary, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun ModelOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = if (selected) Accent else TextPrimary, fontSize = 14.sp)
            Text(subtitle, color = TextSecondary, fontSize = 11.sp)
        }
        if (selected) {
            Text("✓", color = Accent, fontSize = 14.sp)
        }
    }
}

@Composable
private fun IconButtonBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            // 顶部四个按钮也吃高斯模糊，固定 50% 底部白，不跟设置里的滑块走
            .glassSurface(shape = CircleShape, tint = Card, alpha = 0.5f)
            .pressFeedback()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = TextSecondary, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun FadeInOut(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(140)),
        exit = fadeOut(tween(220)),
    ) { content() }
}

/** 面板从下方滑出 + 淡入；收起时反向。用独立 composable 避开 ColumnScope 的同名重载 */
@Composable
private fun PanelInOut(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(160)) + slideInVertically(tween(200)) { it / 3 },
        exit = fadeOut(tween(120)) + slideOutVertically(tween(160)) { it / 3 },
    ) { content() }
}

@Composable
private fun ScrollJumpButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 40.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = TextSecondary,
            modifier = Modifier.size(17.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatSearchOverlay(
    messages: List<Message>,
    onClose: () -> Unit,
    onPick: (Long) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    val results = remember(query, messages) {
        if (query.isBlank()) emptyList()
        else messages.filter { it.text.contains(query, ignoreCase = true) }.reversed()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.25f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
            ) { onClose() },
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Card)
                .hairlineBorder(RoundedCornerShape(18.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                ) { },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.weight(1f).focusRequester(focus),
                    singleLine = true,
                    textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp),
                    cursorBrush = SolidColor(Accent),
                    decorationBox = { inner ->
                        Box {
                            if (query.isEmpty()) {
                                Text(
                                    "搜索这个对话里的消息",
                                    color = TextSecondary,
                                    fontSize = 14.sp,
                                )
                            }
                            inner()
                        }
                    },
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "关闭",
                        tint = TextSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            if (query.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                if (results.isEmpty()) {
                    Text(
                        "没找到包含「$query」的消息",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                } else {
                    Text(
                        "找到 ${results.size} 条",
                        color = TextSecondary,
                        fontSize = 11.sp,
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                        items(results, key = { it.id }) { m ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onPick(m.id) }
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = if (m.role == "user") "我" else "她",
                                    color = Accent,
                                    fontSize = 11.sp,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = m.text.replace('\n', ' '),
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageEnter(
    active: Boolean,
    content: @Composable (Modifier) -> Unit,
) {
    // 只有「刚来的那条」播入场：淡入 + 从下方 36dp 升上来
    val progress = remember { Animatable(if (active) 0f else 1f) }
    LaunchedEffect(active) {
        if (active) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 320f),
            )
        }
    }
    content(
        Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 36.dp.toPx()
        },
    )
}

@Composable
private fun MessageBlock(
    msg: Message,
    personaName: String,
    personaAvatar: String,
    userName: String,
    userAvatar: String,
    modifier: Modifier = Modifier,
    showTools: Boolean = true,
    reasoningStreaming: Boolean = false,
    fontSize: androidx.compose.ui.unit.TextUnit = 15.sp,
    bubbleAlpha: Float = 0.72f,
    reasoningAlpha: Float = 0.55f,
    onRegenerate: () -> Unit = {},
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
) {
    val fromUser = msg.role == "user"
    val clipboard = LocalClipboardManager.current
    val alignment = if (fromUser) Alignment.End else Alignment.Start

    Column(modifier.fillMaxWidth(), horizontalAlignment = alignment) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!fromUser) {
                Avatar(path = personaAvatar, name = personaName, size = 26.dp)
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = if (fromUser) userName else personaName,
                color = TextSecondary,
                fontSize = 11.sp,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (msg.ts > 0) timeFmt.format(Date(msg.ts)) else "",
                color = TextSecondary,
                fontSize = 11.sp,
            )
            if (fromUser) {
                Spacer(Modifier.width(6.dp))
                Avatar(path = userAvatar, name = userName, size = 26.dp)
            }
        }
        Spacer(Modifier.height(4.dp))
        if (!fromUser && msg.reasoning.isNotBlank()) {
            ReasoningCard(
                msgId = msg.id,
                text = msg.reasoning,
                durationMs = msg.reasoningMs,
                streaming = reasoningStreaming,
                surfaceAlpha = reasoningAlpha,
            )
            Spacer(Modifier.height(6.dp))
        }
        Text(
            text = msg.text,
            color = if (msg.error) ErrorTint else TextPrimary,
            fontSize = fontSize,
            lineHeight = (fontSize.value * 1.55f).sp,
            modifier = Modifier
                .widthIn(max = 278.dp)
                .glassSurface(
                    shape = if (fromUser) RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)
                    else RoundedCornerShape(4.dp, 16.dp, 16.dp, 16.dp),
                    tint = if (fromUser) UserBubble else Card,
                    alpha = bubbleAlpha,
                )
                .hairlineBorder(
                    if (fromUser) RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)
                    else RoundedCornerShape(4.dp, 16.dp, 16.dp, 16.dp),
                )
                .padding(horizontal = 13.dp, vertical = 9.dp),
        )
        if (showTools) {
            Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                ToolIcon(Icons.Outlined.ContentCopy, "复制") {
                    clipboard.setText(AnnotatedString(msg.text))
                }
                if (!fromUser) {
                    ToolIcon(Icons.Outlined.Refresh, "重新回复", onRegenerate)
                }
                if (msg.ts > 0) {
                    ToolIcon(Icons.Outlined.Edit, "编辑", onEdit)
                    ToolIcon(Icons.Outlined.DeleteOutline, "删除", onDelete)
                }
            }
        } else {
            // 流式时占住同样的高度，换成正式消息时不会因为多出工具条而跳动
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun ReasoningCard(
    msgId: Long,
    text: String,
    durationMs: Long,
    streaming: Boolean,
    surfaceAlpha: Float = 0.55f,
) {
    // 流式时默认展开（让你看见它在想）；落盘后的消息按消息 id 记住状态，默认收起
    var expanded by remember(msgId) { mutableStateOf(streaming) }
    val turns by animateFloatAsState(if (expanded) 180f else 0f, tween(180), label = "chevron")

    Column(
        modifier = Modifier
            .widthIn(max = 278.dp)
            .animateContentSize()
            .glassSurface(shape = RoundedCornerShape(14.dp), tint = Card, alpha = surfaceAlpha)
            .hairlineBorder(RoundedCornerShape(14.dp))
            .clickable { expanded = !expanded }
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.Lightbulb,
                contentDescription = null,
                tint = Accent.copy(alpha = 0.85f),
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "深度思考",
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
            if (durationMs > 0) {
                Text(
                    text = "  " + formatDuration(durationMs),
                    color = TextSecondary,
                    fontSize = 11.sp,
                )
            }
            if (streaming) {
                Spacer(Modifier.width(6.dp))
                Text("…", color = Accent, fontSize = 12.sp)
            }
            Spacer(Modifier.weight(1f))
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = if (expanded) "收起" else "展开",
                tint = TextSecondary,
                modifier = Modifier.size(16.dp).rotate(turns),
            )
        }
        if (expanded) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = text,
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 19.sp,
            )
        }
    }
}

private fun formatDuration(ms: Long): String =
    if (ms >= 1000) String.format(Locale.US, "%.1fs", ms / 1000f) else "${ms}ms"

@Composable
private fun ToolIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = TextSecondary,
            modifier = Modifier.size(15.dp),
        )
    }
}

@Composable
fun Avatar(
    path: String,
    name: String,
    size: androidx.compose.ui.unit.Dp = 30.dp,
    onClick: (() -> Unit)? = null,
) {
    val bitmap = rememberBitmap(path)
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Accent.copy(alpha = 0.18f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = name.take(1).ifBlank { "?" },
                color = Accent,
                fontSize = (size.value / 2.4f).sp,
            )
        }
    }
}

fun fmtTokens(tokens: Int): String =
    if (tokens >= 1_000_000) String.format(Locale.US, "%.1fM", tokens / 1_000_000f)
    else if (tokens >= 1000) String.format(Locale.US, "%.1fk", tokens / 1000f)
    else tokens.toString()

@Composable
private fun InspirationPanel(
    items: List<String>,
    generating: Boolean,
    onEdit: (String) -> Unit,
    onSend: (String) -> Unit,
    onRefresh: () -> Unit,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Card.copy(alpha = 0.96f))
            .hairlineBorder(RoundedCornerShape(16.dp))
            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (generating) "正在想你会说什么…" else "灵感回复",
                color = TextSecondary,
                fontSize = 11.sp,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !generating, onClick = onRefresh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "换一批",
                    tint = TextSecondary.copy(alpha = if (generating) 0.35f else 0.8f),
                    modifier = Modifier.size(15.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "关闭",
                    tint = TextSecondary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }

        items.forEach { suggestion ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .padding(start = 2.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 铅笔 = 拿到输入框里改；点文字 = 直接发出去
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onEdit(suggestion) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "编辑后发送",
                        tint = Accent.copy(alpha = 0.85f),
                        modifier = Modifier.size(14.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(16.dp)
                        .background(TextSecondary.copy(alpha = 0.22f)),
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSend(suggestion) }
                        .padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                ) {
                    Text(
                        suggestion,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun InputBar(
    value: String,
    onValueChange: (String) -> Unit,
    tokens: Int,
    presetName: String,
    thinking: String,
    surfaceAlpha: Float = 0.78f,
    inspiring: Boolean,
    onOpenMemory: () -> Unit,
    onOpenModel: () -> Unit,
    onOpenThinking: () -> Unit,
    onInspire: () -> Unit,
    onSend: () -> Unit,
) {
    val sendBg by animateColorAsState(
        targetValue = if (value.isBlank()) TextSecondary.copy(alpha = 0.16f) else Accent,
        animationSpec = tween(durationMillis = Motion.Quick),
        label = "sendBg",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .glassSurface(shape = RoundedCornerShape(22.dp), tint = Card, alpha = surfaceAlpha)
            .hairlineBorder(RoundedCornerShape(22.dp))
            .padding(start = 10.dp, end = 8.dp, top = 10.dp, bottom = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            // 灯泡挪到文字左边：离发送键远一些，不容易误触
            Box(
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !inspiring) { onInspire() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lightbulb,
                    contentDescription = "灵感回复",
                    tint = if (inspiring) TextSecondary.copy(alpha = 0.4f) else Accent,
                    modifier = Modifier.size(17.dp),
                )
            }
            Spacer(Modifier.width(6.dp))

            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f).padding(top = 4.dp),
                textStyle = TextStyle(color = TextPrimary, fontSize = 15.sp),
                cursorBrush = SolidColor(Accent),
                maxLines = 5,
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty()) {
                            Text("输入消息", color = TextSecondary, fontSize = 15.sp)
                        }
                        inner()
                    }
                },
            )
        }

        Spacer(Modifier.height(4.dp))

        // 这一行贴着输入框下沿，左边和圆角矩形对齐（不再被灯泡顶进去）
        Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenMemory)
                        .padding(end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedContent(
                        targetState = fmtTokens(tokens),
                        transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(90)) },
                        label = "tok",
                    ) { shown ->
                        Text("≈ $shown tok", color = TextSecondary, fontSize = 11.sp)
                    }
                }

                Text(
                    text = presetName,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .widthIn(max = 132.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenModel)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )

                Text(
                    text = "思考·" + thinkingLabel(thinking),
                    color = if (thinking == "auto" || thinking == "off") TextSecondary else Accent,
                    fontSize = 11.sp,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenThinking)
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                )

                Spacer(Modifier.weight(1f))

                Box(
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(sendBg)
                        .pressFeedback()
                        .clickable { if (value.isNotBlank()) onSend() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Send,
                        contentDescription = "发送",
                        tint = if (value.isBlank()) TextSecondary else OnAccent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
    }
}

@Composable
private fun BarIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = TextSecondary,
            modifier = Modifier.size(17.dp),
        )
    }
}

@Composable
private fun EditMessageDialog(
    initial: String,
    title: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Ink)
                .padding(18.dp),
        ) {
            Text(title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Card)
                    .padding(12.dp),
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp, lineHeight = 21.sp),
                    cursorBrush = SolidColor(Accent),
                    minLines = 4,
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    "取消",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable { onDismiss() }.padding(horizontal = 12.dp, vertical = 8.dp),
                )
                Text(
                    confirmLabel,
                    color = Accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clickable { if (text.isNotBlank()) onSave(text) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}
