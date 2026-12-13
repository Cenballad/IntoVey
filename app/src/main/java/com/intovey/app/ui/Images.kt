package com.intovey.app.ui

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/** 从私有目录读一张图，路径不变就不重复解码。 */
@Composable
fun rememberBitmap(path: String): ImageBitmap? = remember(path) {
    if (path.isBlank()) {
        null
    } else {
        runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
    }
}
