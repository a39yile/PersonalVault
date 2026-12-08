# 构建记录（Build Records）

所有版本均在 **Android 手机内的 Linux 沙箱**（PRoot + Alpine Linux, aarch64）中构建，
不使用 Windows / Android Studio，全程 AI 辅助开发。

## 构建环境

| 组件 | 版本 / 路径 |
|------|-------------|
| JDK | OpenJDK 17.0.18（Alpine, aarch64）`/usr/lib/jvm/java-17-openjdk` |
| Gradle | 9.9.2 `/opt/gradle-9.9.2` |
| Android Gradle Plugin | 9.4.1（内置 Kotlin 支持，无需 kotlin.android 插件） |
| Kotlin | 2.4.20（compose / serialization 插件同版本） |
| Compose BOM | 2026.09.00 |
| COUI | io.github.suqi8.coui.kmp:coui-ui:2.1.0（Maven Central） |
| SDK Platform | android-37.0（API 37） |
| Build Tools | 37.0.0（aapt2 经 qemu-x86_64 包装运行） |
| minSdk / targetSdk | 26 / 37 |

构建命令：

```sh
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
export PATH=$JAVA_HOME/bin:$PATH
/opt/gradle-9.9.2/bin/gradle :app:assembleDebug --no-daemon
```

## 沙箱适配要点（aarch64 PRoot 跑 x86_64 Android 工具链）

1. **JDK 21 不可用**：PRoot 下 JIT mprotect(PROT_EXEC) 失败，统一使用 JDK 17。
2. **aapt2 daemon 修复（关键）**：AGP 9.4.1 从 maven 构件
   `com.android.tools.build:aapt2:9.4.1-15978811` 解压 x86_64 aapt2，
   直接运行失败（Daemon startup failed）。
   修复：替换 Gradle maven 缓存中的 `aapt2-9.4.1-15978811-linux.jar`，
   jar 内 `aapt2` 换成如下 wrapper（原生二进制保留为 `aapt2.orig`）：

   ```sh
   #!/bin/sh
   DIR=$(dirname "$0")
   chmod +x "$DIR/aapt2.orig"   # Gradle 解压后无执行位，qemu 会报 Exec format error
   LD_LIBRARY_PATH=/opt/x86lib exec /usr/bin/qemu-x86_64 "$DIR/aapt2.orig" "$@"
   ```

   注意：改 transform 输出目录无效（每次构建会重新解压覆盖），必须改 maven 缓存 jar 本体。
3. **AGP 9 内置 Kotlin**：不要再 apply `org.jetbrains.kotlin.android`，否则报错。
4. **COUI ThemeController** 的 `colorSchemeMode` 为只读 val，切换亮度模式需
   `remember(mode)` 重建 controller。

## 版本构建明细

| 版本 | 构建时间 (Asia/Shanghai) | 结果 | APK 大小 | SHA-256 | 日志 |
|------|--------------------------|------|----------|---------|------|
| v0.1.0 | 2026-12-08 17:24 | BUILD SUCCESSFUL (18s) | 22,501,544 B | `6e4ea5d0…c5f0e8` | [v0.1.0-build.log](build-logs/v0.1.0-build.log) |
| v0.1.1 | 2026-12-08 17:41 | BUILD SUCCESSFUL (27s) | 29,092,935 B | `80979b2a…d743c7cf` | [v0.1.1-build.log](build-logs/v0.1.1-build.log) |
| v0.1.2 | 2026-12-08 17:45 | BUILD SUCCESSFUL (32s) | 28,694,707 B | `55dcee8b…c4972ef` | [v0.1.2-build.log](build-logs/v0.1.2-build.log) |
| v0.1.3 | 2026-12-08 18:08 | BUILD SUCCESSFUL (29s) | 28,842,343 B | `532adc28…ba0b89d7` | [v0.1.3-build.log](build-logs/v0.1.3-build.log) |
| v0.1.4 | 2026-12-08 19:33 | BUILD SUCCESSFUL (46s, --rerun-tasks) | 53,885,341 B | `03aa0445…a456713c` | [v0.1.4-build.log](build-logs/v0.1.4-build.log) |
| v0.2.0 | 2026-12-08 20:12 | BUILD SUCCESSFUL (1m40s, release+R8) | 30,066,096 B (未加固) | — | [v0.2.0-build.log](build-logs/v0.2.0-build.log) |
| v0.2.0-xop | 2026-12-08 20:15 | 加固 OK (STRIPPED / 1447 方法抽空) | 33,276,799 B | `ea370b2b…baf10e13` | [v0.2.0-hardening.log](build-logs/v0.2.0-hardening.log) |

完整 SHA-256：

```
6e4ea5d0679b97e2d12cff91c549ad63ebe882a93517458812215eb415c5f0e8  PersonalVault_0.1.0.apk
80979b2ad440bf8d9983565e3f0ca55c0f05b577484b7baf892a2472d743c7cf  PersonalVault_0.1.1.apk
55dcee8b89e593cf1ccbd0d88581971b315c3f00020ef4c6fcb8266f5c4972ef  PersonalVault_0.1.2.apk
532adc289ddfbfef8a0977a3894c41bac0b03e4e4799e5930603dd2bba0b89d7  PersonalVault_0.1.3.apk
03aa04457f7b8c63825e64413af4e9632ae9432f9672dba776fdc011a456713c  PersonalVault_0.1.4-totp.apk
ea370b2be0969a2f9e6edab62e0f9996a85b83d393b80135c58df9d1baf10e13  PersonalVault_0.2.0_xop.apk
```

### v0.1.4 说明

支持的 ABI：`armeabi-v7a`、`arm64-v8a`、`x86`、`x86_64`，已在 `ndk.abiFilters` 中显式声明。
32 位 ARM 设备可用扫码：`libbarhopper_v3.so`（ML Kit）在 armeabi-v7a 下为
真实 ARM 32 位 ELF（`e_machine=0x28`）。

新增依赖 `io.github.ujizin:camposer:1.0.3`、`io.github.ujizin:camposer-code-scanner:1.0.3`、
`androidx.camera:camera-core:1.5.3`。APK 由 28.8MB 增至 51.4MB，
增量主要是 ML Kit 条码识别的 tflite 模型（`assets/mlkit_barcode_models/`，约 930KB）
及其原生库；该类库仅提供 aarch64/arm 原生实现，因此扫码功能只能在真机验证，
模拟器需使用 arm64 镜像。

Camposer 是 Compose Multiplatform 库，`rememberCameraSession` 位于
`com.ujizin.camposer.session` 包（不是库根包），选择器用 `CamSelector.Back`；
分析器通过 `CameraSession.rememberCodeImageAnalyzer(...)` 获得。

## 排错历程（v0.1.0 首次构建，8 轮迭代）

| 轮次 | 错误 | 处理 |
|------|------|------|
| 1 | kotlin.android 插件与 AGP9 冲突 | 移除插件，用 AGP 内置 Kotlin |
| 2 | SDK location not found | 写 local.properties 指向 /opt/android-sdk |
| 3 | COUI ThemeController val 重赋值 | remember(mode) 重建 |
| 4-7 | aapt2 Daemon startup failed / Exec format error | 定位 maven jar → qemu wrapper + chmod 修复 |
| 8 | 图标 vector fillColor="none" 非法 | 改 #00FFFFFF 透明填充 → BUILD SUCCESSFUL |

各版本 APK 以 GitHub Release 附件形式发布（仓库本体只存源码与构建记录，避免大文件膨胀）。
## v0.2.0 加固链

加固工具 XopProtector 0.8.6 的 `:packer` 是纯 Java 模块，可在本沙箱用
Gradle 8.14.3 + JDK 17 直接构建；壳产物（`shell-files/`）取自官方 Windows 便携包，
内含跨平台 `protector-packer.jar` 与 4 个 ABI 的 `libprotector.so`，无需本机跑 NDK。

完整根因分析、复现命令与校验方法见 [hardening.md](hardening.md)。
