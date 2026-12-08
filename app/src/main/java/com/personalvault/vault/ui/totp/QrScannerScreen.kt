package com.personalvault.vault.ui.totp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.personalvault.vault.i18n.str
import com.personalvault.vault.ui.theme.LocalTokens
import com.ujizin.camposer.CameraPreview
import com.ujizin.camposer.controller.camera.CameraController
import com.ujizin.camposer.codescanner.CodeAnalyzerListener
import com.ujizin.camposer.codescanner.CodeResult
import com.ujizin.camposer.codescanner.CodeType
import com.ujizin.camposer.codescanner.rememberCodeImageAnalyzer
import com.ujizin.camposer.session.rememberCameraSession
import com.ujizin.camposer.state.properties.selector.CamSelector

/**
 * 二维码扫描页：相机实时预览 + ML Kit 条码分析。
 *
 * 只识别 QR 码；识别成功后立即回调并退出（避免连续重复触发）。
 * 拿不到相机权限时显示提示 + 授权按钮；相机不可用时降级提示用户手动输入。
 */
@Composable
fun QrScannerScreen(onBack: () -> Unit, onScanned: (String) -> Unit) {
    val tokens = LocalTokens.current
    val ctx = LocalContext.current

    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var failure by remember { mutableStateOf<String?>(null) }
    var consumed by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
    }
    LaunchedEffect(Unit) {
        if (!granted) permLauncher.launch(Manifest.permission.CAMERA)
    }

    val latestOnScanned by rememberUpdatedState(onScanned)

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (granted) {
            val controller = remember { CameraController() }
            val session = rememberCameraSession(controller)
            val listener = remember {
                CodeAnalyzerListener { result: CodeResult ->
                    if (!consumed) {
                        consumed = true
                        latestOnScanned(result.text)
                    }
                }
            }
            val analyzer = session.rememberCodeImageAnalyzer(
                codeTypes = listOf(CodeType.QRCode),
                onError = { failure = it.message ?: it.toString() },
                codeAnalyzerListener = listener,
            )

            CameraPreview(
                modifier = Modifier.fillMaxSize(),
                cameraSession = session,
                camSelector = CamSelector.Back,
                imageAnalyzer = analyzer,
            ) {
                // 取景框
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .size(240.dp)
                        .background(Color(0x22FFFFFF), androidx.compose.foundation.shape.RoundedCornerShape(24.dp)),
                )
                Text(
                    str("key:scannerHint"),
                    color = Color.White,
                    fontFamily = tokens.fontFamily,
                    fontSize = 14.sp,
                    modifier = Modifier.align(Alignment.Center).padding(top = 300.dp),
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 40.dp, start = 8.dp)
                        .background(Color(0x66000000), CircleShape),
                ) {
                    Icon(Icons.Filled.Close, str("key:back"), tint = Color.White)
                }
                failure?.let {
                    Column(
                        Modifier.align(Alignment.BottomCenter).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(str("key:scannerError"), color = Color.White, fontFamily = tokens.fontFamily)
                        Text(it, color = Color(0xFFFFB4AB), fontFamily = tokens.fontFamily, fontSize = 11.sp)
                    }
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    str("key:scannerPermission"),
                    color = Color.White, fontFamily = tokens.fontFamily, fontSize = 15.sp,
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = { permLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text(str("key:scannerGrant"), fontFamily = tokens.fontFamily)
                }
                Spacer(Modifier.height(16.dp))
                Button(onClick = onBack) {
                    Text(str("key:back"), fontFamily = tokens.fontFamily)
                }
            }
        }
    }
}
