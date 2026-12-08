# Personal Vault

Android 优先的个人密码管理器 · 全程在手机 Linux 沙箱内由 AI 辅助开发构建。

> ⚠️ 开发阶段项目：仅使用测试数据，未经独立安全审查，请勿存放真实重要密码。

## 功能规划

- 普通密码管理（AES-256-GCM 加密存储）
- TOTP / 2FA（RFC 6238）
- Passkey（Android Credential Provider）
- Android Autofill 自动填充
- WebDAV 加密同步（坚果云优先，HTTP/HTTPS 自动识别）

## UI 架构

- Kotlin + Jetpack Compose
- **双皮肤**：Material 3 与 [COUI](https://github.com/suqi8/coui)（ColorOS 17 风格），运行时切换
- **一个皮肤一个字体**：M3 = Roboto，COUI = OPPO OPlusSans 3.0
- 统一设计令牌 `DesignTokens` + `ThemeProvider` 扩展接口，UI 与业务/数据层彻底分离
- 挖孔屏/全面屏安全区适配（`SafeArea.kt`）
- 浅色 / 深色 / 跟随系统

## 构建

在 aarch64 Linux（PRoot/Alpine）沙箱内直接构建，详见
[docs/build-records.md](docs/build-records.md)（含 x86_64 aapt2 的 qemu 适配方案）。

```sh
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
/opt/gradle-9.9.2/bin/gradle :app:assembleDebug --no-daemon
```

常规 Android Studio / Gradle 环境亦可构建（AGP 9.4.1 + JDK 17，minSdk 26 / target 37）。

## 版本

见 [CHANGELOG.md](CHANGELOG.md)。各版本 APK 在 Releases 页下载。

| 版本 | 说明 |
|------|------|
| v0.1.2 | 皮肤字体真正生效（tokens.fontFamily） |
| v0.1.1 | 挖孔屏适配 + 双皮肤字体打包 |
| v0.1.0 | 阶段1：基础工程 + M3/COUI 双主题架构 |