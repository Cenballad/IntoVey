package com.intovey.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.intovey.app.core.model.CompressPreset
import com.intovey.app.core.model.Summary
import com.intovey.app.core.model.THRESHOLD_MAX
import com.intovey.app.core.model.THRESHOLD_MIN
import com.intovey.app.core.model.formatThreshold
import com.intovey.app.core.model.newCompressPresetId
import com.intovey.app.core.model.parseThreshold
import com.intovey.app.ui.theme.Accent
import com.intovey.app.ui.theme.Card
import com.intovey.app.ui.theme.Ink
import com.intovey.app.ui.theme.Motion
import com.intovey.app.ui.theme.TextPrimary
import com.intovey.app.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val summaryTimeFmt = SimpleDateFormat("MM-dd HH:mm", Locale.CHINA)

@Composable
fun MemoryScreen(vm: ChatViewModel, onBack: () -> Unit) {
    val settings = vm.settings
    val conversation = vm.activeConversation

    var editingSummary by remember { mutableStateOf<Summary?>(null) }
    var renamingSummary by remember { mutableStateOf<Summary?>(null) }
    var summaryActions by remember { mutableStateOf<Summary?>(null) }

    var presetActions by remember { mutableStateOf<CompressPreset?>(null) }
    var editingPreset by remember { mutableStateOf<CompressPreset?>(null) }
    var renamingPreset by remember { mutableStateOf<CompressPreset?>(null) }
    var creatingPreset by remember { mutableStateOf(false) }

    var confirmClear by remember { mutableStateOf(false) }
    var editingThreshold by remember { mutableStateOf(false) }

    val activeSummaryId = conversation?.activeSummaryId ?: -1L
    val activeSummary = vm.summaries.firstOrNull { it.id == activeSummaryId } ?: vm.summaries.lastOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp),
    ) {
        GlassTopBar(title = "上下文与压缩", onBack = onBack)

        Spacer(Modifier.height(10.dp))
        Text(
            "旧对话会被压成摘要，之后只带摘要说话。可以保留多次摘要，随时切回某一次。",
            color = TextSecondary,
            fontSize = 12.sp,
            lineHeight = 18.sp,
        )

        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassCard(RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("当前上下文", color = TextSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(4.dp))
                Text("≈ ${fmtTokens(vm.contextTokens)} tok", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("自动压缩", color = TextSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    if (!settings.autoCompress) "已关闭" else "超过 ${formatThreshold(settings.compressThreshold)}",
                    color = if (settings.autoCompress) Accent else TextSecondary,
                    fontSize = 13.sp,
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        val compressShape = RoundedCornerShape(16.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(compressShape)
                .background(if (vm.compressing) Card.copy(alpha = 0.72f) else Accent.copy(alpha = 0.16f))
                .border(1.dp, Accent.copy(alpha = if (vm.compressing) 0.10f else 0.28f), compressShape)
                .clickable(enabled = !vm.compressing) { vm.compressNow() }
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (vm.compressing) "压缩中…" else "立即压缩",
                color = if (vm.compressing) TextSecondary else Accent,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        SectionTitle("自动压缩")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassCard(RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("超过阈值时自动压缩", color = TextPrimary, fontSize = 13.sp)
                Text(
                    "在每条回复结束后检查一次",
                    color = TextSecondary,
                    fontSize = 11.sp,
                )
            }
            Toggle(checked = settings.autoCompress, onChange = { vm.setAutoCompress(it) })
        }

        if (settings.autoCompress) {
            Spacer(Modifier.height(10.dp))
            ThresholdSlider(
                current = settings.compressThreshold,
                onChange = { vm.setThreshold(it) },
                onEdit = { editingThreshold = true },
            )
        }

        SectionTitle("保留轮次")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassCard(RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("压缩时保留最近几轮", color = TextPrimary, fontSize = 13.sp)
                Text(
                    "一轮 = 你发一条 + 她回一条；保留的部分不进摘要",
                    color = TextSecondary,
                    fontSize = 11.sp,
                )
            }
            Spacer(Modifier.width(8.dp))
            RoundStepper(
                value = settings.compressKeepRounds,
                onChange = { vm.setKeepRounds(it) },
            )
        }

        SectionTitle("压缩预设")
        Text(
            "长按预设可以重命名、编辑提示词或删除。",
            color = TextSecondary,
            fontSize = 11.sp,
        )
        Spacer(Modifier.height(8.dp))
        settings.compressPresets.forEach { preset ->
            val selected = settings.activeCompressPresetId == preset.id
            val presetShape = RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(presetShape)
                    .background(if (selected) Accent.copy(alpha = 0.16f) else Card.copy(alpha = 0.72f))
                    .hairlineBorder(presetShape)
                    .combinedClickable(
                        onClick = { vm.setCompressPresetActive(preset.id) },
                        onLongClick = { presetActions = preset },
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    preset.name,
                    color = if (selected) Accent else TextPrimary,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f),
                )
                if (preset.builtin) {
                    Text("内置", color = TextSecondary, fontSize = 10.sp)
                }
                if (selected) {
                    Spacer(Modifier.width(8.dp))
                    Text("✓", color = Accent, fontSize = 12.sp)
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { creatingPreset = true }
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text("+ 新建预设", color = Accent, fontSize = 13.sp)
        }

        SectionTitle("摘要 (${vm.summaries.size})")
        if (vm.summaries.isEmpty()) {
            Text(
                "还没有压缩过。聊得久了会自动压，也可以点上面的按钮手动压。",
                color = TextSecondary,
                fontSize = 13.sp,
            )
        } else {
            Text(
                "长按一条摘要可以切换使用、重命名、编辑或删除。",
                color = TextSecondary,
                fontSize = 11.sp,
            )
            Spacer(Modifier.height(8.dp))
            vm.summaries.reversed().forEach { summary ->
                SummaryRow(
                    summary = summary,
                    active = summary.id == activeSummary?.id,
                    onClick = { summaryActions = summary },
                    onLongClick = { summaryActions = summary },
                )
            }
        }

        SectionTitle("这个对话")
        Text(
            "当前对话：${conversation?.title ?: "—"}",
            color = TextPrimary,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "删除后消息和摘要都会清空，无法恢复。",
            color = TextSecondary,
            fontSize = 11.sp,
        )
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .glassCard(RoundedCornerShape(14.dp))
                .clickable { confirmClear = true }
                .padding(vertical = 13.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("删除这个对话的记忆", color = Color(0xFFB4472F), fontSize = 13.sp)
        }

        Spacer(Modifier.height(40.dp))
    }

    // ---------- 弹窗 ----------

    summaryActions?.let { summary ->
        SummaryActionsDialog(
            summary = summary,
            isActive = summary.id == activeSummary?.id,
            onDismiss = { summaryActions = null },
            onUse = {
                vm.activateSummary(summary.id)
                summaryActions = null
            },
            onRename = {
                summaryActions = null
                renamingSummary = summary
            },
            onEdit = {
                summaryActions = null
                editingSummary = summary
            },
            onDelete = {
                vm.deleteSummary(summary.id)
                summaryActions = null
            },
        )
    }

    presetActions?.let { preset ->
        PresetActionsDialog(
            preset = preset,
            canDelete = settings.compressPresets.size > 1,
            onDismiss = { presetActions = null },
            onRename = {
                presetActions = null
                renamingPreset = preset
            },
            onEdit = {
                presetActions = null
                editingPreset = preset
            },
            onDelete = {
                vm.deleteCompressPreset(preset.id)
                presetActions = null
            },
        )
    }

    editingSummary?.let { summary ->
        TextEditDialog(
            title = "编辑摘要",
            initial = summary.text,
            minLines = 8,
            readOnly = false,
            onDismiss = { editingSummary = null },
            onSave = {
                vm.updateSummaryText(summary.id, it)
                editingSummary = null
            },
        )
    }

    renamingSummary?.let { summary ->
        TextEditDialog(
            title = "重命名摘要",
            initial = summary.label(),
            minLines = 1,
            onDismiss = { renamingSummary = null },
            onSave = {
                vm.renameSummary(summary.id, it)
                renamingSummary = null
            },
        )
    }

    editingPreset?.let { preset ->
        CompressPresetDialog(
            initial = preset,
            isNew = false,
            canDelete = settings.compressPresets.size > 1,
            onDismiss = { editingPreset = null },
            onSave = {
                vm.upsertCompressPreset(it)
                editingPreset = null
            },
            onDelete = {
                vm.deleteCompressPreset(preset.id)
                editingPreset = null
            },
        )
    }

    renamingPreset?.let { preset ->
        TextEditDialog(
            title = "重命名预设",
            initial = preset.name,
            minLines = 1,
            onDismiss = { renamingPreset = null },
            onSave = {
                vm.upsertCompressPreset(preset.copy(name = it.trim()))
                renamingPreset = null
            },
        )
    }

    if (creatingPreset) {
        CompressPresetDialog(
            initial = CompressPreset(id = newCompressPresetId(), name = "", prompt = ""),
            isNew = true,
            canDelete = false,
            onDismiss = { creatingPreset = false },
            onSave = {
                vm.upsertCompressPreset(it)
                creatingPreset = false
            },
            onDelete = {},
        )
    }

    if (confirmClear) {
        ConfirmDialog(
            title = "删除记忆",
            message = "这个对话的消息和摘要都会被清空，无法恢复。",
            onDismiss = { confirmClear = false },
            onConfirm = {
                vm.clearConversationMemory()
                confirmClear = false
            },
        )
    }

    if (editingThreshold) {
        ThresholdInputDialog(
            current = vm.settings.compressThreshold,
            onDismiss = { editingThreshold = false },
            onSave = {
                vm.setThreshold(it)
                editingThreshold = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoundStepper(value: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Card.copy(alpha = 0.78f))
            .hairlineBorder(RoundedCornerShape(14.dp))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .clickable(enabled = value > 0) { onChange(value - 1) },
            contentAlignment = Alignment.Center,
        ) {
            Text("−", color = if (value > 0) TextPrimary else TextSecondary.copy(alpha = 0.3f), fontSize = 16.sp)
        }
        Text(
            "$value 轮",
            color = Accent,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .clickable(enabled = value < 10) { onChange(value + 1) },
            contentAlignment = Alignment.Center,
        ) {
            Text("+", color = if (value < 10) TextPrimary else TextSecondary.copy(alpha = 0.3f), fontSize = 16.sp)
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ThresholdSlider(current: Int, onChange: (Int) -> Unit, onEdit: () -> Unit) {
    var slider by remember(current) { mutableFloatStateOf(current / 1000f) }
    val display by animateFloatAsState(
        targetValue = slider,
        animationSpec = tween(durationMillis = if (slider == current / 1000f) 0 else 0),
        label = "v",
    )
    val value = (display * 1000).toInt().coerceIn(THRESHOLD_MIN, THRESHOLD_MAX)

    Column(
        Modifier
            .fillMaxWidth()
            .glassCard(RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Slider(
            value = slider,
            onValueChange = { slider = it },
            onValueChangeFinished = { onChange((slider * 1000).toInt().coerceIn(THRESHOLD_MIN, THRESHOLD_MAX)) },
            valueRange = (THRESHOLD_MIN / 1000f)..(THRESHOLD_MAX / 1000f),
            colors = SliderDefaults.colors(
                thumbColor = Accent,
                activeTrackColor = Accent,
                inactiveTrackColor = TextSecondary.copy(alpha = 0.20f),
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
            thumb = {
                Box(
                    modifier = Modifier
                        .size(width = 6.dp, height = 28.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Accent),
                )
            },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("10K", color = TextSecondary, fontSize = 10.sp)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onEdit)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(formatThreshold(value) + " ✎", color = Accent, fontSize = 12.sp)
            }
            Text("1M", color = TextSecondary, fontSize = 10.sp)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SummaryRow(
    summary: Summary,
    active: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val summaryShape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(summaryShape)
            .background(if (active) Accent.copy(alpha = 0.16f) else Card.copy(alpha = 0.72f))
            .hairlineBorder(summaryShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                summary.label(),
                color = if (active) Accent else TextPrimary,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (active) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Accent.copy(alpha = 0.18f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text("使用中", color = Accent, fontSize = 9.sp)
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            "${summaryTimeFmt.format(Date(summary.createdAt))} · 覆盖 ${summary.messageCount} 条",
            color = TextSecondary,
            fontSize = 10.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            summary.text,
            color = TextSecondary,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SummaryActionsDialog(
    summary: Summary,
    isActive: Boolean,
    onDismiss: () -> Unit,
    onUse: () -> Unit,
    onRename: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Ink)
                .padding(14.dp),
        ) {
            Text(
                summary.label(),
                color = TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
            )
            if (!isActive) {
                ActionRow("使用这条摘要", Accent, onUse)
            }
            ActionRow("重命名", TextPrimary, onRename)
            ActionRow("编辑内容", TextPrimary, onEdit)
            ActionRow("删除", Color(0xFFB4472F), onDelete)
            Spacer(Modifier.height(4.dp))
            ActionRow("取消", TextSecondary, onDismiss)
        }
    }
}

@Composable
private fun PresetActionsDialog(
    preset: CompressPreset,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Ink)
                .padding(14.dp),
        ) {
            Text(
                preset.name,
                color = TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
            )
            ActionRow("编辑提示词", TextPrimary, onEdit)
            ActionRow("重命名", TextPrimary, onRename)
            if (canDelete) {
                ActionRow("删除", Color(0xFFB4472F), onDelete)
            }
            Spacer(Modifier.height(4.dp))
            ActionRow("取消", TextSecondary, onDismiss)
        }
    }
}

@Composable
private fun ActionRow(label: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
    ) {
        Text(label, color = color, fontSize = 14.sp)
    }
}

@Composable
private fun CompressPresetDialog(
    initial: CompressPreset,
    isNew: Boolean,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (CompressPreset) -> Unit,
    onDelete: () -> Unit,
) {
    var name by remember { mutableStateOf(initial.name) }
    var prompt by remember { mutableStateOf(initial.prompt) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Ink)
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
        ) {
            Text(
                if (isNew) "新建压缩预设" else "编辑预设",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(10.dp))
            DarkField("名称", name, { name = it }, "概念摘要")
            Spacer(Modifier.height(4.dp))
            Text("压缩提示词", color = TextSecondary, fontSize = 11.sp)
            Spacer(Modifier.height(5.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Card)
                    .padding(12.dp),
            ) {
                BasicTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(
                        color = TextPrimary,
                        fontSize = 12.sp,
                        lineHeight = 19.sp,
                    ),
                    cursorBrush = SolidColor(Accent),
                    minLines = 10,
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PrimaryButton(if (isNew) "创建" else "保存") {
                    if (prompt.isNotBlank()) {
                        onSave(
                            initial.copy(
                                name = name.trim().ifBlank { "自定义预设" },
                                prompt = prompt.trim(),
                            ),
                        )
                    }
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
                    "取消",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { onDismiss() }.padding(6.dp),
                )
            }
        }
    }
}

@Composable
private fun TextEditDialog(
    title: String,
    initial: String,
    minLines: Int,
    readOnly: Boolean = false,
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
                    textStyle = TextStyle(color = TextPrimary, fontSize = 13.sp, lineHeight = 20.sp),
                    cursorBrush = SolidColor(Accent),
                    readOnly = readOnly,
                    minLines = minLines,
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
                    "保存",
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

@Composable
private fun ThresholdInputDialog(current: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var text by remember { mutableStateOf(formatThreshold(current)) }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Ink)
                .padding(18.dp),
        ) {
            Text("自动压缩阈值", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(4.dp))
            Text(
                "直接填数字，默认单位 K；填 1M 就是一百万。范围 10K – 1M。",
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Card)
                    .padding(horizontal = 12.dp, vertical = 11.dp),
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it; error = null },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp),
                    cursorBrush = SolidColor(Accent),
                    singleLine = true,
                )
            }
            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = Color(0xFFB4472F), fontSize = 11.sp)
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
                    "保存",
                    color = Accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable {
                        val parsed = parseThreshold(text)
                        if (parsed == null) error = "请输入数字，比如 100 或 1M" else onSave(parsed)
                    }.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun Toggle(checked: Boolean, onChange: (Boolean) -> Unit) {
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 700f),
        label = "toggle",
    )
    val track by animateColorAsState(
        targetValue = if (checked) Accent.copy(alpha = 0.85f) else TextSecondary.copy(alpha = 0.22f),
        animationSpec = tween(durationMillis = Motion.Quick),
        label = "track",
    )
    Box(
        modifier = Modifier
            .size(46.dp, 26.dp)
            .clip(CircleShape)
            .background(track)
            .clickable { onChange(!checked) },
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = (2 + progress * 20).dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(Card),
        )
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Ink)
                .padding(18.dp),
        ) {
            Text(title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(10.dp))
            Text(message, color = TextSecondary, fontSize = 13.sp, lineHeight = 20.sp)
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    "取消",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable { onDismiss() }.padding(horizontal = 12.dp, vertical = 8.dp),
                )
                Text(
                    "删除",
                    color = Color(0xFFB4472F),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable { onConfirm() }.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}
