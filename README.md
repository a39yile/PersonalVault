# Personal Vault

Android 优先的个人密码管理器 · 全程在手机 Linux 沙箱内由 AI 辅助开发构建。

- **applicationId**：`io.github.a39yile.keysggg`
- **签名**：所有构建类型（debug / release / 加固重签）统一使用 `Istaroth` 密钥，见 [签名说明](#签名)
- **测试机型**：一加 13（OnePlus 13）· 系统版本 `PJZ110_17.0.1.202`（Android 17）
  （同一信息也写在 CHANGELOG 与应用内 设置 → 关于）
- **许可证**：[Apache License 2.0](LICENSE)（Copyright 2026 a39yile）

> ⚠️ 开发阶段项目：仅使用测试数据，未经独立安全审查，请勿存放真实重要密码。
> ⚠️ 当前交付**未加固**构建；APK 加固（XopProtector）推迟到项目大体完成后进行。

## 功能规划

已实现：

- 普通密码管理（AES-256-GCM 加密存储）
- 多档案：每个档案独立加密文件 + 独立 Android Keystore 密钥
- TOTP / 2FA（RFC 6238），支持二维码扫描录入、导入 / 导出、双击复制
- 随机密码生成器（可选长度与字符集）
- 自定义字段、分类、收藏、搜索
- 多语言：内置简体中文 / English，可导入 `.json` 语言包（见 [docs/language-pack.md](docs/language-pack.md)）

尚未实现：

- Passkey（Android Credential Provider）（正在开发中）
- Android Autofill 自动填充（正在开发中）
- WebDAV 加密同步（坚果云优先，HTTP/HTTPS 自动识别）（正在开发中）
- 主密码 + Argon2id 密钥派生层（当前密钥仅由 Android Keystore 保护）（正在开发中）

## UI 架构

- Kotlin + Jetpack Compose
- **双皮肤**：Material 3 与 [COUI](https://github.com/suqi8/coui)（ColorOS 17 风格），运行时切换
- **一个皮肤一个字体**：M3 = Roboto，COUI = OPPO OPlusSans 3.0
- 统一设计令牌 `DesignTokens` + `ThemeProvider` 扩展接口，UI 与业务/数据层彻底分离
- 挖孔屏/全面屏安全区适配（`SafeArea.kt`）
- 浅色 / 深色 / 跟随系统

## 设置页

`工具 → 设置`（或密码页右上角齿轮）包含：外观与主题、语言、安全、关于，以及
**「项目与开源」分区**——列出本项目地址与全部引用项目地址，
点击整行或右侧图标交给系统浏览器打开，也可一键复制链接。

> 本应用**没有 INTERNET 权限**：打开链接是交给系统浏览器完成的，应用自身不发起任何网络请求。

引用清单的单一数据源是
[`ProjectLinks.kt`](app/src/main/java/io/github/a39yile/keysggg/ui/about/ProjectLinks.kt)，
新增依赖时在那里加一行即可，用途说明走 i18n key（中英已内置）。

## 签名

签名密钥库 `keystore/Istaroth.jks`（伊斯塔露 / Istaroth），
证书 DN 各字段、别名与文件名全部为 `Istaroth`：

```
CN=Istaroth, OU=Istaroth, O=Istaroth, L=Istaroth, ST=Istaroth, C=CN
```

- 有效期 10000 天（至 2054 年），RSA 2048 / SHA256withRSA
- `debug` 与 `release` 都绑定该 `signingConfig`，加固工具重签时也用同一把密钥，
  因此**装到设备上的任何包签名都一致**
- 密码与路径写在 `keystore.properties`
- **`*.jks` 与 `keystore.properties` 都在 `.gitignore` 中，不入库**（公钥仓库泄露签名密钥＝别人能冒充你发版）
- 缺失这两个文件时构建自动退回未签名，并打印 `[Istaroth]` 警告，方便他人编译验证

密钥库备份放在设备 `/sdcard/01/`（`Istaroth.jks` + `Istaroth-签名说明.md`）。

## 构建

在 aarch64 Linux（PRoot/Alpine）沙箱内直接构建，详见
[docs/build-records.md](docs/build-records.md)（含 x86_64 aapt2 的 qemu 适配方案）。

```sh
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
/opt/gradle-9.9.2/bin/gradle :app:assembleRelease --no-daemon
```

发布包另需加固（R8 之后套壳，DEX 加密 + 方法抽空 + RASP），
步骤与踩坑见 [docs/hardening.md](docs/hardening.md)。

常规 Android Studio / Gradle 环境亦可构建（AGP 9.4.1 + JDK 17，minSdk 26 / target 37）。

## 版本

见 [CHANGELOG.md](CHANGELOG.md)。各版本 APK 在 Releases 页下载。

| 版本 | 说明 |
|------|------|
| v0.2.1 | 包名改为 `io.github.a39yile.keysggg`；签名统一为 Istaroth；设置页新增项目/引用项目地址与崩溃日志导出；密码与验证码多选删除；扫码支持相册识别；主题持久化；系统返回键回上一级 |
| v0.2.0 | R8 混淆 + XopProtector 加固（Compose DEX 加密生效）；语言包规范 |
| v0.1.4 | TOTP 双击复制；显式声明 ABI（含 armeabi-v7a） |
| v0.1.2 | 皮肤字体真正生效（tokens.fontFamily） |
| v0.1.1 | 挖孔屏适配 + 双皮肤字体打包 |
| v0.1.0 | 阶段1：基础工程 + M3/COUI 双主题架构 |

> v0.2.1 起包名与签名同时变更，**不能覆盖安装 v0.2.0 及更早的旧签名包**（签名不同），
> 需卸载旧包后全新安装（旧档案数据不会迁移）。同签名的后续版本可正常覆盖安装。
