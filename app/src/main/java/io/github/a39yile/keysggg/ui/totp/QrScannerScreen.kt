package io.github.a39yile.keysggg.ui.totp

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import io.github.a39yile.keysggg.i18n.LocaleManager
import io.github.a39yile.keysggg.i18n.str
import io.github.a39yile.keysggg.ui.theme.LocalTokens
import com.ujizin.camposer.CameraPreview
import com.ujizin.camposer.controller.camera.CameraController
import com.ujizin.camposer.codescanner.CodeAnalyzerListener
import com.ujizin.camposer.codescanner.CodeResult
import com.ujizin.camposer.codescanner.CodeType
import com.ujizin.camposer.codescanner.rememberCodeImageAnalyzer
import com.ujizin.camposer.session.rememberCameraSession
import com.ujizin.camposer.state.properties.selector.CamSelector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/**
 * 二维码扫描页：相机实时预览 + ML Kit 条码分析，另支持**从相册选图识别**。
 *
 * 只识别 QR 码；识别成功后立即回调并退出（避免连续重复触发）。
 * 拿不到相机权限时显示提示 + 授权按钮 + 相册入口；相机不可用时降级提示用户手动输入。
 *
 * 相册识别不依赖相机权限：直接把选中的位图喂给 ML Kit 的 BarcodeScanner。
 */
@Composable
fun QrScannerScreen(onBack: () -> Unit, onScanned: (String) -> Unit) {
    val tokens = LocalTokens.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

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

    /** 相册选图 → 解码 → 回调。失败把原因写进 failure 显示在页面上。 */
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) { runCatching { decodeQrFromUri(ctx, uri) }.getOrNull() }
            when {
                text.isNullOrBlank() -> failure = LocaleManager.t("key:galleryNoCode")
                !consumed -> {
                    consumed = true
                    latestOnScanned(text)
                }
            }
        }
    }
    fun pickFromGallery() {
        failure = null
        runCatching { galleryLauncher.launch("image/*") }
            .onFailure { failure = LocaleManager.t("key:galleryFailed", it.message ?: it.toString()) }
    }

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
                Row(Modifier.align(Alignment.TopStart).padding(top = 40.dp, start = 8.dp)) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.background(Color(0x66000000), CircleShape),
                    ) { Icon(Icons.Filled.Close, str("key:back"), tint = Color.White) }
                    Spacer(Modifier.size(8.dp))
                    IconButton(
                        onClick = { pickFromGallery() },
                        modifier = Modifier.background(Color(0x66000000), CircleShape),
                    ) { Icon(Icons.Filled.Image, str("key:scanFromGallery"), tint = Color.White) }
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
                    color = Color.White,
                    fontFamily = tokens.fontFamily,
                    fontSize = 15.sp,
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = { permLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text(str("key:scannerGrant"), fontFamily = tokens.fontFamily)
                }
                Spacer(Modifier.height(16.dp))
                // 没有相机权限也能从相册识别二维码
                Button(onClick = { pickFromGallery() }) {
                    Icon(Icons.Filled.Image, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(str("key:scanFromGallery"), fontFamily = tokens.fontFamily)
                }
                Spacer(Modifier.height(16.dp))
                Button(onClick = onBack) {
                    Text(str("key:back"), fontFamily = tokens.fontFamily)
                }
                failure?.let {
                    Spacer(Modifier.height(16.dp))
                    Text(it, color = Color(0xFFFFB4AB), fontFamily = tokens.fontFamily, fontSize = 12.sp)
                }
            }
        }
    }
}

/**
 * 解码相册图片里的二维码。
 *
 * 先按 1600px 边长降采样再喂 ML Kit，避免大图 OOM；
 * BarcodeScanner 用完即 close（ML Kit 客户端不 close 会占 native 资源）。
 */
private suspend fun decodeQrFromUri(ctx: Context, uri: Uri): String? {
    val bitmap = loadSampledBitmap(ctx, uri, maxSide = 1600) ?: return null
    val options = BarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
        .build()
    val scanner = BarcodeScanning.getClient(options)
    return try {
        suspendCancellableCoroutine { cont ->
            scanner.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { list ->
                    cont.resume(list.firstNotNullOfOrNull { it.rawValue?.takeIf { s -> s.isNotBlank() } })
                }
                .addOnFailureListener { cont.resume(null) }
        }
    } finally {
        runCatching { scanner.close() }
        runCatching { bitmap.recycle() }
    }
}

private fun loadSampledBitmap(ctx: Context, uri: Uri, maxSide: Int): android.graphics.Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (bounds.outWidth / sample > maxSide || bounds.outHeight / sample > maxSide) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
}
