package com.personalvault.vault.ui.main

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personalvault.vault.ui.password.PasswordDetailScreen
import com.personalvault.vault.ui.password.PasswordEditScreen
import com.personalvault.vault.ui.password.PasswordListScreen
import com.personalvault.vault.ui.password.PasswordViewModel
import com.personalvault.vault.ui.theme.ThemeSelfCheckScreen
import com.personalvault.vault.ui.theme.contentSafePadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier

/**
 * 应用导航宿主（阶段2：轻量状态导航，未引入 navigation 库）。
 *
 * 页面栈：列表 → 详情 → 编辑；主题自检页从列表右上角设置进入。
 * 根容器统一做挖孔屏/全面屏安全区避让。
 */
private sealed interface Screen {
    data object List : Screen
    data class Detail(val id: String) : Screen
    data class Edit(val id: String?) : Screen   // null = 新增
    data object Theme : Screen
}

@Composable
fun AppRoot() {
    val vm: PasswordViewModel = viewModel()
    var screen by remember { mutableStateOf<Screen>(Screen.List) }
    // 详情→编辑→保存后回到详情；列表→新增→保存后回列表
    var backAfterEdit by remember { mutableStateOf<Screen>(Screen.List) }

    Box(Modifier.fillMaxSize().contentSafePadding()) {
        when (val s = screen) {
            Screen.List -> PasswordListScreen(
                vm = vm,
                onOpen = { screen = Screen.Detail(it.id) },
                onAdd = {
                    backAfterEdit = Screen.List
                    screen = Screen.Edit(null)
                },
                onOpenTheme = { screen = Screen.Theme },
            )

            is Screen.Detail -> {
                val entry = vm.get(s.id)
                if (entry == null) {
                    screen = Screen.List
                } else {
                    PasswordDetailScreen(
                        entry = entry,
                        vm = vm,
                        onBack = { screen = Screen.List },
                        onEdit = {
                            backAfterEdit = Screen.Detail(s.id)
                            screen = Screen.Edit(s.id)
                        },
                    )
                }
            }

            is Screen.Edit -> PasswordEditScreen(
                existing = s.id?.let { vm.get(it) },
                vm = vm,
                onDone = { screen = backAfterEdit },
            )

            Screen.Theme -> ThemeSelfCheckScreen(onBack = { screen = Screen.List })
        }
    }
}