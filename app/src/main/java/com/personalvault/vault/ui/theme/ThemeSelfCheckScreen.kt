package com.personalvault.vault.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 主题引擎自检页（原阶段1首页，现为设置入口）。
 * 皮肤/亮度切换 + 当前字体 + 安全区数值。
 */
@Composable
fun ThemeSelfCheckScreen(onBack: () -> Unit) {
    val tokens = LocalTokens.current
    val style = LocalUiStyle.current
    val safe = LocalSafeAreaInsets.current

    Column(
        Modifier
            .fillMaxSize()
            .background(tokens.background)
            .padding(tokens.spaceL),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回", tint = tokens.onBackground)
            }
            Text(
                "主题设置",
                color = tokens.onBackground,
                fontFamily = tokens.fontFamily,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(tokens.spaceM))

        Column(
            Modifier
                .fillMaxWidth()
                .background(tokens.surface, RoundedCornerShape(tokens.cornerMedium))
                .padding(tokens.spaceL),
        ) {
            Text("当前皮肤", color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 12.sp)
            Text(
                style.displayName,
                color = tokens.primary,
                fontFamily = tokens.fontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(tokens.spaceS))
            Text(
                if (style == UiStyle.COUI) "字体：OPPO OPlusSans 3.0" else "字体：Roboto",
                color = tokens.onSurfaceVariant,
                fontFamily = tokens.fontFamily,
                fontSize = 12.sp,
            )
        }
        Spacer(Modifier.height(tokens.spaceL))

        Text("选择皮肤", color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 14.sp)
        Spacer(Modifier.height(tokens.spaceS))
        Row(horizontalArrangement = Arrangement.spacedBy(tokens.spaceS)) {
            Button(onClick = { ThemeStateHolder.setStyle(UiStyle.Material) }) {
                Text(UiStyle.Material.displayName, fontFamily = tokens.fontFamily)
            }
            Button(onClick = { ThemeStateHolder.setStyle(UiStyle.COUI) }) {
                Text(UiStyle.COUI.displayName, fontFamily = tokens.fontFamily)
            }
        }
        Spacer(Modifier.height(tokens.spaceL))

        Text("选择亮度", color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 14.sp)
        Spacer(Modifier.height(tokens.spaceS))
        Row(horizontalArrangement = Arrangement.spacedBy(tokens.spaceS)) {
            Button(onClick = { ThemeStateHolder.setMode(ThemeMode.System) }) {
                Text(ThemeMode.System.displayName, fontFamily = tokens.fontFamily)
            }
            Button(onClick = { ThemeStateHolder.setMode(ThemeMode.Light) }) {
                Text(ThemeMode.Light.displayName, fontFamily = tokens.fontFamily)
            }
            Button(onClick = { ThemeStateHolder.setMode(ThemeMode.Dark) }) {
                Text(ThemeMode.Dark.displayName, fontFamily = tokens.fontFamily)
            }
        }

        Spacer(Modifier.weight(1f))
        Text(
            "安全区：顶部 ${safe.top.value.toInt()}dp · 底部 ${safe.bottom.value.toInt()}dp",
            color = tokens.primary,
            fontFamily = tokens.fontFamily,
            fontSize = 11.sp,
        )
    }
}