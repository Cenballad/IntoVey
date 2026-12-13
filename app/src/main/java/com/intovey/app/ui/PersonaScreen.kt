package com.intovey.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.intovey.app.ui.theme.Accent
import com.intovey.app.ui.theme.Card
import com.intovey.app.ui.theme.Ink
import com.intovey.app.ui.theme.TextPrimary
import com.intovey.app.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonaScreen(vm: ChatViewModel, onBack: () -> Unit) {
    val settings = vm.settings
    val persona = vm.activePersona

    var name by remember(persona.id, persona.name) { mutableStateOf(persona.name) }
    var prompt by remember(persona.id, persona.prompt) { mutableStateOf(persona.prompt) }
    var confirmDelete by remember { mutableStateOf(false) }
    var pickTarget by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val path = vm.importImage(uri) ?: return@rememberLauncherForActivityResult
            when (pickTarget) {
                "avatar" -> vm.updatePersona(persona.copy(avatar = path))
                "wallpaper" -> vm.setWallpaper(path)
            }
        }
    }

    fun pick(target: String) {
        pickTarget = target
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).clickable { onBack() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "返回",
                    tint = TextSecondary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
            Text("角色设置", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Medium)
        }

        SectionTitle("角色")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(
                path = persona.avatar,
                name = persona.name,
                size = 56.dp,
                onClick = { pick("avatar") },
            )
            Spacer(Modifier.width(14.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Card)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (name.isEmpty()) {
                    Text("她的名字", color = TextSecondary, fontSize = 14.sp)
                }
                BasicTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(color = TextPrimary, fontSize = 15.sp),
                    cursorBrush = SolidColor(Accent),
                    singleLine = true,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "点头像换图",
            color = TextSecondary,
            fontSize = 10.sp,
        )
        Spacer(Modifier.height(10.dp))
        DarkField("人格提示词", prompt, { prompt = it }, "她是谁、怎么说话", minLines = 6)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton("保存") {
                vm.updatePersona(
                    persona.copy(
                        name = name.trim().ifBlank { "助手" },
                        prompt = prompt.ifBlank { persona.prompt },
                    ),
                )
            }
            SmallButton("恢复默认提示词") { vm.restoreDefaultPersona(persona.id) }
        }

        SectionTitle("聊天背景")
        Text(
            text = if (persona.wallpaper.isBlank()) "还没有设置壁纸" else "已设置壁纸",
            color = TextSecondary,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SmallButton("选择壁纸") { pick("wallpaper") }
            if (persona.wallpaper.isNotBlank()) {
                SmallButton("移除") { vm.setWallpaper("") }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("壁纸透明度 ${(persona.wallpaperAlpha * 100).toInt()}%", color = TextSecondary, fontSize = 12.sp)
        Slider(
            value = persona.wallpaperAlpha,
            onValueChange = { vm.setWallpaperAlpha(it) },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = Accent,
                activeTrackColor = Accent,
                inactiveTrackColor = Card,
            ),
            thumb = {
                Box(
                    modifier = Modifier
                        .size(width = 5.dp, height = 28.dp)
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(Accent),
                )
            },
        )

        Spacer(Modifier.height(40.dp))
    }
}
