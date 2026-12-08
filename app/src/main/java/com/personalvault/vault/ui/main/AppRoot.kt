package com.personalvault.vault.ui.main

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
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.vault.ui.theme.DesignTokens
import com.personalvault.vault.ui.theme.LocalTokens
import com.personalvault.vault.ui.theme.LocalUiStyle
import com.personalvault.vault.ui.theme.ThemeMode
import com.personalvault.vault.ui.theme.ThemeStateHolder
import com.personalvault.vault.ui.theme.UiStyle
import com.personalvault.vault.ui.theme.LocalSafeAreaInsets
import com.personalvault.vault.ui.theme.contentSafePadding

/**
 * 应用根界面（主题引擎自检页）。
 *
 * 字体约定（一个皮肤一个字体）：
 * 所有文字显式使用 tokens.fontFamily —— 它由当前皮肤的 ThemeProvider 注入
 * （M3 = Roboto，COUI = OPPO OPlusSans）。不依赖组件库内部的默认字体，
 * 保证切换皮肤时字体一定跟着变。
 *
 * 挖孔屏适配：根容器 contentSafePadding() 避让顶部挖孔/状态栏与底部手势条。
 */
@Composable
fun AppRoot() {
    val tokens = LocalTokens.current
    val style = LocalUiStyle.current
    val safe = LocalSafeAreaInsets.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background)
            .contentSafePadding()
            .padding(tokens.spaceL),
    ) {
        // 标题区
        Text(
            text = "Personal Vault",
            color = tokens.onBackground,
            fontFamily = tokens.fontFamily,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "主题引擎自检 · Stage 1",
            color = tokens.onSurfaceVariant,
            fontFamily = tokens.fontFamily,
            fontSize = 14.sp,
        )
        Spacer(Modifier.height(tokens.spaceL))

        // 状态卡片
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.surface, RoundedCornerShape(tokens.cornerMedium))
                .padding(tokens.spaceL),
        ) {
            Text(
                text = "当前皮肤",
                color = tokens.onSurfaceVariant,
                fontFamily = tokens.fontFamily,
                fontSize = 12.sp,
            )
            Text(
                text = style.displayName,
                color = tokens.primary,
                fontFamily = tokens.fontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(tokens.spaceS))
            Text(
                text = if (style == UiStyle.COUI) "字体：OPPO OPlusSans 3.0" else "字体：Roboto",
                color = tokens.onSurfaceVariant,
                fontFamily = tokens.fontFamily,
                fontSize = 12.sp,
            )
        }
        Spacer(Modifier.height(tokens.spaceM))

        // 组件可用性提示
        Row(horizontalArrangement = Arrangement.spacedBy(tokens.spaceS)) {
            StatusChip(tokens, label = "Material 3 组件可用", active = true)
            StatusChip(tokens, label = "COUI 组件可用", active = true)
        }
        Spacer(Modifier.height(tokens.spaceL))

        // 皮肤切换
        Text("选择皮肤", color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 14.sp)
        Spacer(Modifier.height(tokens.spaceS))
        Row(horizontalArrangement = Arrangement.spacedBy(tokens.spaceS)) {
            SwitchButton(
                label = UiStyle.Material.displayName,
                tokens = tokens,
            ) { ThemeStateHolder.setStyle(UiStyle.Material) }
            SwitchButton(
                label = UiStyle.COUI.displayName,
                tokens = tokens,
            ) { ThemeStateHolder.setStyle(UiStyle.COUI) }
        }
        Spacer(Modifier.height(tokens.spaceL))

        // 亮度切换
        Text("选择亮度", color = tokens.onSurfaceVariant, fontFamily = tokens.fontFamily, fontSize = 14.sp)
        Spacer(Modifier.height(tokens.spaceS))
        Row(horizontalArrangement = Arrangement.spacedBy(tokens.spaceS)) {
            SwitchButton(
                label = ThemeMode.System.displayName,
                tokens = tokens,
            ) { ThemeStateHolder.setMode(ThemeMode.System) }
            SwitchButton(
                label = ThemeMode.Light.displayName,
                tokens = tokens,
            ) { ThemeStateHolder.setMode(ThemeMode.Light) }
            SwitchButton(
                label = ThemeMode.Dark.displayName,
                tokens = tokens,
            ) { ThemeStateHolder.setMode(ThemeMode.Dark) }
        }

        Spacer(Modifier.weight(1f))

        Text(
            text = "版本 0.1.2 · UI 抽象层已建立（ThemeProvider / DesignTokens）",
            color = tokens.onSurfaceVariant,
            fontFamily = tokens.fontFamily,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(tokens.spaceS))
        Text(
            text = "安全区：顶部 ${safe.top.value.toInt()}dp · 底部 ${safe.bottom.value.toInt()}dp（挖孔/手势条已避让）",
            color = tokens.primary,
            fontFamily = tokens.fontFamily,
            fontSize = 11.sp,
        )
    }
}

/** 小状态胶囊。 */
@Composable
private fun StatusChip(
    tokens: DesignTokens,
    label: String,
    active: Boolean,
) {
    val bg = if (active) tokens.surface else tokens.surfaceVariant
    val fg = if (active) tokens.onSurface else tokens.onSurfaceVariant
    Text(
        text = "✓ $label",
        color = fg,
        fontFamily = tokens.fontFamily,
        fontSize = 12.sp,
        modifier = Modifier
            .background(bg, RoundedCornerShape(tokens.cornerSmall))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/** 切换按钮（文字显式用皮肤字体，避免按钮内部默认样式覆盖）。 */
@Composable
private fun SwitchButton(
    label: String,
    tokens: DesignTokens,
    onClick: () -> Unit,
) {
    Button(onClick = onClick) {
        Text(
            text = label,
            fontFamily = tokens.fontFamily,
        )
    }
}