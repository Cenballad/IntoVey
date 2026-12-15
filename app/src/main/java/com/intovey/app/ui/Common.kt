package com.intovey.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.intovey.app.ui.theme.Accent
import com.intovey.app.ui.theme.Card
import com.intovey.app.ui.theme.Ink
import com.intovey.app.ui.theme.OnAccent
import com.intovey.app.ui.theme.TextPrimary
import com.intovey.app.ui.theme.TextSecondary
import com.intovey.app.ui.theme.pressFeedback

@Composable
fun Modifier.hairlineBorder(shape: Shape): Modifier =
    this.border(1.dp, TextSecondary.copy(alpha = 0.10f), shape)

/** 二级页面统一用的半透明玻璃卡片：圆角裁切 + 主题底色半透明 + 细描边 */
@Composable
fun Modifier.glassCard(
    shape: RoundedCornerShape = RoundedCornerShape(18.dp),
    alpha: Float = 0.72f,
): Modifier = this
    .clip(shape)
    .background(Card.copy(alpha = alpha.coerceIn(0f, 1f)))
    .hairlineBorder(shape)

/** 二级页面统一的顶栏：毛玻璃圆形返回键 + 加粗大标题 */
@Composable
fun GlassTopBar(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Card.copy(alpha = 0.70f))
                .hairlineBorder(CircleShape)
                .pressFeedback()
                .clickable { onBack() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "返回",
                tint = TextPrimary,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.size(10.dp))
        Text(title, color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SectionTitle(text: String) {
    Spacer(Modifier.height(24.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(width = 3.dp, height = 14.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Accent.copy(alpha = 0.85f)),
        )
        Spacer(Modifier.size(8.dp))
        Text(text, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
fun DarkField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    password: Boolean = false,
    minLines: Int = 1,
) {
    Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Text(label, color = TextSecondary, fontSize = 11.sp)
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .glassCard(RoundedCornerShape(14.dp), 0.72f)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            if (value.isEmpty()) {
                Text(placeholder, color = TextSecondary, fontSize = 13.sp)
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                modifier = Modifier.fillMaxWidth(),
                textStyle = TextStyle(color = TextPrimary, fontSize = 13.sp, lineHeight = 20.sp),
                cursorBrush = SolidColor(Accent),
                minLines = minLines,
                visualTransformation = if (password) {
                    PasswordVisualTransformation()
                } else {
                    VisualTransformation.None
                },
            )
        }
    }
}

@Composable
fun ChipPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(shape)
            .background(if (selected) Accent.copy(alpha = 0.18f) else Card.copy(alpha = 0.72f))
            .border(
                1.dp,
                if (selected) Accent.copy(alpha = 0.38f) else TextSecondary.copy(alpha = 0.10f),
                shape,
            )
            .pressFeedback()
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label.ifBlank { "未命名" }, color = if (selected) Accent else TextSecondary, fontSize = 12.sp)
    }
}

@Composable
fun PrimaryButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Accent)
            .pressFeedback()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = OnAccent, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun SmallButton(label: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .height(44.dp)
            .clip(shape)
            .background(Card.copy(alpha = 0.72f))
            .hairlineBorder(shape)
            .pressFeedback()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = TextSecondary, fontSize = 12.sp)
    }
}
