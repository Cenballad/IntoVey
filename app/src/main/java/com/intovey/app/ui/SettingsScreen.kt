package com.intovey.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.intovey.app.BuildConfig
import com.intovey.app.core.model.FONT_STEPS
import com.intovey.app.core.model.PROVIDER_PRESETS
import com.intovey.app.core.model.PresetModel
import com.intovey.app.core.model.Provider
import com.intovey.app.core.model.THINKING_FORMATS
import com.intovey.app.core.model.fontLabel
import com.intovey.app.core.model.fontSp
import com.intovey.app.ui.theme.Accent
import com.intovey.app.ui.theme.Card
import com.intovey.app.ui.theme.Ink
import com.intovey.app.ui.theme.TextPrimary
import com.intovey.app.ui.theme.TextSecondary
import com.intovey.app.ui.theme.motionEnabled
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(vm: ChatViewModel, onBack: () -> Unit) {
    val settings = vm.settings
    var creating by remember { mutableStateOf(false) }
    var editingModel by remember { mutableStateOf<Pair<Provider, PresetModel>?>(null) }

    var pickTarget by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && pickTarget == "user") {
            vm.importImage(uri)?.let { vm.setUserProfile(settings.userName, it) }
        }
    }

    var userName by remember(settings.userName) { mutableStateOf(settings.userName) }

    var confirmRestore by remember { mutableStateOf<android.net.Uri?>(null) }
    var confirmKelivo by remember { mutableStateOf<android.net.Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri -> if (uri != null) vm.backupTo(uri) }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) confirmRestore = uri }

    val kelivoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) confirmKelivo = uri }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp),
    ) {
        GlassTopBar(title = "设置", onBack = onBack)

        SectionTitle("外观")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "system" to "跟随系统",
                "light" to "浅色",
                "dark" to "深色",
            ).forEach { (value, label) ->
                ChipPill(label, settings.themeMode == value) { vm.setThemeMode(value) }
            }
        }

        SectionTitle("字体大小")
        FontSizeSlider(current = settings.fontStep, onChange = { vm.setFontStep(it) })

        SectionTitle("高斯模糊")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassCard(RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text(
                "输入框、消息气泡和深度思考卡片会实时模糊背后的壁纸；拖动滑块调各自底色的不透明度，越低越通透。",
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
            Spacer(Modifier.height(10.dp))
            AlphaSlider("输入框透明度", settings.inputAlpha, { vm.setInputAlpha(it) })
            Spacer(Modifier.height(8.dp))
            AlphaSlider("消息气泡透明度", settings.bubbleAlpha, { vm.setBubbleAlpha(it) })
            Spacer(Modifier.height(8.dp))
            AlphaSlider("思考内容透明度", settings.reasoningAlpha, { vm.setReasoningAlpha(it) })
        }

        SectionTitle("我的名片")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassCard(RoundedCornerShape(18.dp))
                .padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(
                    path = settings.userAvatar,
                    name = settings.userName,
                    size = 48.dp,
                    onClick = {
                        pickTarget = "user"
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    DarkField("名称", userName, { userName = it }, "你的名字")
                }
            }
            Spacer(Modifier.height(10.dp))
            PrimaryButton("保存") {
                vm.setUserProfile(userName.trim().ifBlank { "我" }, settings.userAvatar)
            }
        }

        SectionTitle("数据备份")
        Text(
            "备份包是一个 zip，里面有角色、对话、消息、头像和背景，也包含模型配置里的 API key，请妥善保管。",
            color = TextSecondary,
            fontSize = 11.sp,
            lineHeight = 16.sp,
        )
        Spacer(Modifier.height(10.dp))
        BackupRow(
            title = "立即备份",
            subtitle = "选一个位置保存 zip",
            enabled = !vm.dataBusy,
        ) {
            val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.US)
                .format(java.util.Date())
            exportLauncher.launch("IntoVey-backup-$stamp.zip")
        }
        Spacer(Modifier.height(8.dp))
        BackupRow(
            title = "从备份文件导入",
            subtitle = "选 IntoVey 的备份包，可合并或覆盖",
            enabled = !vm.dataBusy,
        ) {
            restoreLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
        }
        Spacer(Modifier.height(8.dp))
        BackupRow(
            title = "从 Kelivo 导入",
            subtitle = "选 Kelivo 的备份包，可合并或覆盖",
            enabled = !vm.dataBusy,
        ) {
            kelivoLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
        }

        if (vm.dataBusy) {
            Spacer(Modifier.height(10.dp))
            Text("处理中…", color = Accent, fontSize = 12.sp)
        }
        vm.dataNotice?.let { notice ->
            Spacer(Modifier.height(10.dp))
            val bad = notice.contains("失败") || notice.contains("不是") || notice.contains("没有")
            Text(
                notice,
                color = if (bad) Color(0xFFB4472F) else Accent,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                modifier = Modifier.clickable { vm.clearDataNotice() },
            )
        }

        SectionTitle("模型")
        Text(
            "每个供应商下可以有很多模型；某个对话可以单独指定用哪个。",
            color = TextSecondary,
            fontSize = 11.sp,
            lineHeight = 16.sp,
        )
        Spacer(Modifier.height(10.dp))

        settings.providers.forEach { provider ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
                    .glassCard(RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(provider.label(), color = TextPrimary, fontSize = 14.sp)
                        Text(
                            text = if (provider.isFake) "不联网，本地回显" else provider.baseUrl,
                            color = TextSecondary,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (settings.providers.size > 1) {
                        Text(
                            "删除",
                            color = Color(0xFFB4472F),
                            fontSize = 11.sp,
                            modifier = Modifier
                                .clickable { vm.deleteProvider(provider.id) }
                                .padding(6.dp),
                        )
                    }
                }

                provider.models.forEach { model ->
                    val isDefault = model.id == settings.activePresetId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { editingModel = provider to model }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            model.label(),
                            color = TextPrimary,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f),
                        )
                        if (isDefault) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Accent.copy(alpha = 0.16f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text("默认", color = Accent, fontSize = 9.sp)
                            }
                        } else {
                            Text(
                                "设为默认",
                                color = Accent,
                                fontSize = 10.sp,
                                modifier = Modifier
                                    .clickable { vm.setActivePreset(model.id) }
                                    .padding(4.dp),
                            )
                        }
                    }
                }

                Text(
                    "+ 添加模型",
                    color = Accent,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .clickable { creating = true }
                        .padding(vertical = 4.dp),
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SmallButton("+ 新建供应商") { creating = true }
        }

        Spacer(Modifier.height(26.dp))
        Text(
            "IntoVey ${BuildConfig.VERSION_NAME} · build ${BuildConfig.VERSION_CODE}",
            color = TextSecondary.copy(alpha = 0.3f),
            fontSize = 11.sp,
        )
        Spacer(Modifier.height(40.dp))
    }

    if (creating) {
        NewProviderFlow(vm = vm, onDismiss = { creating = false })
    }

    editingModel?.let { (provider, model) ->
        EditModelDialog(
            initial = model,
            canDelete = provider.models.size > 1,
            onDismiss = { editingModel = null },
            onSave = {
                vm.updateModel(provider.id, it)
                editingModel = null
            },
            onDelete = {
                vm.deleteModel(provider.id, model.id)
                editingModel = null
            },
        )
    }

    confirmRestore?.let { uri ->
        ImportModeDialog(
            title = "恢复备份",
            onMerge = {
                confirmRestore = null
                vm.restoreFrom(uri, merge = true)
            },
            onReplace = {
                confirmRestore = null
                vm.restoreFrom(uri, merge = false)
            },
            onCancel = { confirmRestore = null },
        )
    }

    confirmKelivo?.let { uri ->
        ImportModeDialog(
            title = "从 Kelivo 导入",
            onMerge = {
                confirmKelivo = null
                vm.importKelivo(uri, replace = false)
            },
            onReplace = {
                confirmKelivo = null
                vm.importKelivo(uri, replace = true)
            },
            onCancel = { confirmKelivo = null },
        )
    }
}

@Composable
private fun ImportModeDialog(
    title: String,
    onMerge: () -> Unit,
    onReplace: () -> Unit,
    onCancel: () -> Unit,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onCancel,
        containerColor = Card,
        title = { Text(title, color = TextPrimary, fontSize = 16.sp) },
        text = {
            Text(
                "合并：保留现在的角色和对话，把备份里的内容追加进来。\n覆盖：先清空当前全部数据，再导入备份里的内容。",
                color = TextSecondary,
                fontSize = 13.sp,
                lineHeight = 20.sp,
            )
        },
        confirmButton = {
            Row {
                Text(
                    "合并",
                    color = Accent,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clickable(onClick = onMerge)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                )
                Text(
                    "覆盖",
                    color = Color(0xFFB4472F),
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clickable(onClick = onReplace)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        },
        dismissButton = {
            Text(
                "取消",
                color = TextSecondary,
                fontSize = 14.sp,
                modifier = Modifier
                    .clickable(onClick = onCancel)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            )
        },
    )
}

/** 新建供应商 → 选模型，两步 */
@Composable
private fun NewProviderFlow(vm: ChatViewModel, onDismiss: () -> Unit) {
    val settings = vm.settings
    var step by remember { mutableStateOf(1) }
    var providerId by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var baseUrl by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }

    if (step == 1) {
        Dialog(onDismissRequest = onDismiss) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Ink)
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text("新建供应商", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "先填地址和 key，下一步再挑模型。",
                    color = TextSecondary,
                    fontSize = 11.sp,
                )
                Spacer(Modifier.height(10.dp))
                Text("常用供应商（点一下自动填地址）", color = TextSecondary, fontSize = 10.sp)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PROVIDER_PRESETS.forEach { preset ->
                        ChipPill(preset.label, name == preset.label) {
                            name = preset.label
                            baseUrl = preset.baseUrl
                        }
                    }
                }
                DarkField("供应商名", name, { name = it }, "OpenCode Go")
                DarkField("接口地址", baseUrl, { baseUrl = it }, "https://api.deepseek.com/v1")
                DarkField("API Key", apiKey, { apiKey = it }, "sk-...", password = true)
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "取消",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        modifier = Modifier.clickable { onDismiss() }.padding(6.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    PrimaryButton("下一步") {
                        if (name.isBlank() && baseUrl.isBlank()) return@PrimaryButton
                        val provider = vm.addProvider(
                            name = name.trim().ifBlank { "供应商" },
                            baseUrl = baseUrl.trim(),
                            apiKey = apiKey.trim(),
                            models = emptyList(),
                        )
                        providerId = provider.id
                        step = 2
                    }
                }
            }
        }
    } else {
        val provider = settings.providers.firstOrNull { it.id == providerId }
        ModelPickerSheet(
            vm = vm,
            providerId = providerId,
            providerName = provider?.label() ?: name,
            baseUrl = provider?.baseUrl ?: baseUrl,
            apiKey = provider?.apiKey ?: apiKey,
            onDone = onDismiss,
        )
    }
}

/** 第二步：手动加 / 检测后批量勾选 */
@Composable
private fun ModelPickerSheet(
    vm: ChatViewModel,
    providerId: String,
    providerName: String,
    baseUrl: String,
    apiKey: String,
    onDone: () -> Unit,
) {
    val settings = vm.settings
    val provider = settings.providers.firstOrNull { it.id == providerId }
    var manual by remember { mutableStateOf("") }
    var detecting by remember { mutableStateOf(false) }
    var detected by remember { mutableStateOf<List<String>>(emptyList()) }
    var checked by remember { mutableStateOf<Set<String>>(emptySet()) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Dialog(onDismissRequest = onDone) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Ink)
                .padding(18.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text("选择模型", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(
                providerName,
                color = TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(12.dp))

            // 手动输入一个加一个
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Card)
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                ) {
                    if (manual.isEmpty()) {
                        Text("手动输入模型 ID", color = TextSecondary, fontSize = 12.sp)
                    }
                    BasicTextField(
                        value = manual,
                        onValueChange = { manual = it },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(color = TextPrimary, fontSize = 12.sp),
                        cursorBrush = SolidColor(Accent),
                        singleLine = true,
                    )
                }
                Spacer(Modifier.width(8.dp))
                SmallButton("加入") {
                    if (manual.isNotBlank()) {
                        vm.addModels(providerId, listOf(manual.trim()))
                        manual = ""
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SmallButton(if (detecting) "检测中…" else "检测模型") {
                    if (!detecting) {
                        scope.launch {
                            detecting = true
                            error = null
                            detected = emptyList()
                            checked = emptySet()
                            try {
                                detected = vm.detectModels(baseUrl, apiKey)
                                if (detected.isEmpty()) error = "这个地址没有返回可用模型"
                            } catch (t: Throwable) {
                                error = t.message ?: "检测失败"
                            } finally {
                                detecting = false
                            }
                        }
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    "按地址和 key 拉取 /models",
                    color = TextSecondary,
                    fontSize = 10.sp,
                )
            }

            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = Color(0xFFB4472F), fontSize = 11.sp, lineHeight = 16.sp)
            }

            if (detected.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "勾选后可批量加入（${checked.size}/${detected.size}）",
                    color = TextSecondary,
                    fontSize = 11.sp,
                )
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    detected.forEach { id ->
                        val on = id in checked
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (on) Accent.copy(alpha = 0.12f) else Card)
                                .clickable {
                                    checked = if (on) checked - id else checked + id
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                id,
                                color = if (on) Accent else TextPrimary,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f),
                            )
                            Text(if (on) "✓" else "", color = Accent, fontSize = 12.sp)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                PrimaryButton("加入选中的 ${checked.size} 个") {
                    if (checked.isNotEmpty()) {
                        vm.addModels(providerId, checked.toList())
                        checked = emptySet()
                        detected = detected.filterNot { it in checked }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                "已加入：${provider?.models?.size ?: 0} 个",
                color = TextSecondary,
                fontSize = 11.sp,
            )
            provider?.models?.forEach { m ->
                Text(
                    "· " + m.label(),
                    color = TextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }

            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    "完成",
                    color = Accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable { onDone() }.padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun BackupRow(
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = if (enabled) TextPrimary else TextSecondary,
                fontSize = 14.sp,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                color = TextSecondary,
                fontSize = 10.sp,
                lineHeight = 14.sp,
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun FontSizeSlider(current: Int, onChange: (Int) -> Unit) {
    val initial = current.coerceIn(0, FONT_STEPS.lastIndex)
    var targetIndex by remember { mutableIntStateOf(initial) }
    val settle = remember { Animatable(initial.toFloat()) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val motion = motionEnabled()
    val d = if (motion) 1 else 0
    val slideSpec = tween<Float>(durationMillis = 220 * d, easing = FastOutSlowInEasing)
    val labels = remember { FONT_STEPS.indices.map { fontLabel(it) } }

    // 外部改了当前档位才对齐；自己改的（已等于 targetIndex）不能打断滑动动画
    LaunchedEffect(current) {
        val i = current.coerceIn(0, FONT_STEPS.lastIndex)
        if (i != targetIndex) {
            targetIndex = i
            settle.snapTo(i.toFloat())
        }
    }
    val sliderValue = settle.value
    val shownIndex = sliderValue.roundToInt().coerceIn(0, FONT_STEPS.lastIndex)

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val thumbHeight by animateDpAsState(
        targetValue = if (pressed) 36.dp else 28.dp,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 600f),
        label = "fontThumbHeight",
    )

    fun snapTo(index: Int, duringDrag: Boolean) {
        val clamped = index.coerceIn(0, FONT_STEPS.lastIndex)
        targetIndex = clamped
        scope.launch {
            settle.animateTo(
                clamped.toFloat(),
                if (duringDrag) tween(110, easing = FastOutSlowInEasing) else slideSpec,
            )
        }
        if (duringDrag) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .glassCard(RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "今天过得还好吗？",
                color = TextPrimary,
                fontSize = fontSp(shownIndex).sp,
                lineHeight = (fontSp(shownIndex) * 1.5f).sp,
                modifier = Modifier.weight(1f),
            )
            Text(fontLabel(shownIndex), color = Accent, fontSize = 12.sp)
        }
        SteppedSlider(
            value = sliderValue,
            maxIndex = FONT_STEPS.lastIndex,
            thumbHeight = thumbHeight,
            interactionSource = interaction,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            onSnap = { snapTo(it, true) },
            onRelease = {
                onChange(targetIndex)
                scope.launch {
                    settle.animateTo(targetIndex.toFloat(), animationSpec = slideSpec)
                }
            },
        )
        Spacer(Modifier.height(2.dp))
        SteppedSliderLabels(
            labels = labels,
            currentIndex = shownIndex,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            onPick = { idx ->
                targetIndex = idx
                onChange(idx)
                scope.launch {
                    settle.animateTo(idx.toFloat(), animationSpec = slideSpec)
                }
            },
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun AlphaSlider(label: String, value: Float, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text("$label  ${(value * 100).roundToInt()}%", color = TextSecondary, fontSize = 12.sp)
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..1f,
            modifier = Modifier.fillMaxWidth().height(30.dp),
            colors = SliderDefaults.colors(
                thumbColor = Accent,
                activeTrackColor = Accent,
                inactiveTrackColor = TextSecondary.copy(alpha = 0.20f),
            ),
            thumb = {
                Box(
                    modifier = Modifier
                        .size(width = 5.dp, height = 22.dp)
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(Accent),
                )
            },
        )
    }
}

@Composable
private fun EditModelDialog(
    initial: PresetModel,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (PresetModel) -> Unit,
    onDelete: () -> Unit,
) {
    var displayName by remember { mutableStateOf(initial.displayName) }
    var thinkingFormat by remember { mutableStateOf(initial.thinkingFormat) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Ink)
                .padding(18.dp),
        ) {
            Text(initial.modelId, color = TextSecondary, fontSize = 12.sp, maxLines = 2)
            Spacer(Modifier.height(10.dp))
            DarkField("模型名称", displayName, { displayName = it }, "默认跟随模型 ID")
            Spacer(Modifier.height(12.dp))
            Text("思考参数格式", color = TextSecondary, fontSize = 11.sp)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                THINKING_FORMATS.forEach { (value, label) ->
                    ChipPill(label, thinkingFormat == value) { thinkingFormat = value }
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PrimaryButton("保存") {
                    onSave(initial.copy(displayName = displayName.trim(), thinkingFormat = thinkingFormat))
                }
                Spacer(Modifier.weight(1f))
                if (canDelete) {
                    Text(
                        "删除",
                        color = Color(0xFFB4472F),
                        fontSize = 13.sp,
                        modifier = Modifier.clickable { onDelete() }.padding(6.dp),
                    )
                }
                Text(
                    "关闭",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { onDismiss() }.padding(6.dp),
                )
            }
        }
    }
}
