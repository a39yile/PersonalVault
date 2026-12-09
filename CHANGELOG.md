# 更新日志（Changelog）

Personal Vault — Android 优先的个人密码管理器。
全部版本在 Android 手机上的 Linux 沙箱（PRoot/Alpine, aarch64）内直接构建。

---

## v0.2.1 (versionCode 7) — 2026-12-08 21:45

**包名重命名 + Istaroth 统一签名 + 设置页项目地址 + 一批体验修复**

> ⚠️ 破坏性变更：applicationId 与签名证书同时更换，**不能覆盖安装 v0.2.0 及更早版本**，
> 需卸载旧包后全新安装。旧档案数据（`vault*.enc` 与 Android Keystore 密钥）不迁移
> ——本次按「不管能不能保存数据」处理。

变更：

- **包名**：`com.personalvault.vault` → `io.github.a39yile.keysggg`。
  同步更新了 `namespace` / `applicationId`、全部 Kotlin 包声明与目录结构、
  R8 keep 规则、加固 `--hollow-prefix`、`scripts/dexcheck.py` 默认前缀。
  FileProvider authority 走 `${applicationId}.fileprovider`，自动跟随。
- **签名统一为 Istaroth（伊斯塔露）**：新增 `keystore/Istaroth.jks`，
  证书 DN 各字段、别名、文件名全部为 `Istaroth`
  （`CN=Istaroth, OU=Istaroth, O=Istaroth, L=Istaroth, ST=Istaroth, C=CN`，
  RSA 2048 / SHA256withRSA，有效期 10000 天，至 2054-04-25）。
  `debug` 与 `release` 两个 buildType 都绑定该 signingConfig，
  XopProtector 加固重签也用同一把 → **装到设备上的任何包证书都一致**。
  证书 SHA-256 `e18c632661b8d1063bf872a165f0d51b9760c499d22d827499e87a3ade182d41`。
  - `*.jks` 与 `keystore.properties` 已在 `.gitignore` 中（公开仓库不泄露签名密钥）；
    缺失时构建自动退回未签名并打印 `[Istaroth]` 警告，他人 clone 也能编译。
  - 备份：`/sdcard/01/Istaroth.jks` + `/sdcard/01/Istaroth-签名说明.md`。
- **Android Keystore 主密钥别名**：`personalvault_master_key` → `Istaroth_master_key`。
- **设置页新增「项目与开源」分区**：
  - 本项目地址 https://github.com/a39yile/PersonalVault
  - 引用项目地址 10 条：COUI、Jetpack Compose、Camposer、AndroidX CameraX、
    ML Kit Barcode Scanning、kotlinx.serialization、Kotlin、OPPO Sans、Roboto、XopProtector
  - 点击整行或右侧图标交给系统浏览器打开，另一个图标一键复制 URL；
    「关于」里新增显示当前包名，便于核对装的是哪个包。
  - 数据源集中在 `ui/about/ProjectLinks.kt`，新增依赖只要加一行；
    用途说明走 i18n key（中英各 +20 键，共 183 键），第三方语言包也能翻译。
  - 应用仍然**没有 INTERNET 权限**：打开链接由系统浏览器完成，应用自身不发网络请求。
- **README 重写**：已实现 / 未实现功能分开列，未实现的一律在文字后标注「（正在开发中）」；
  新增签名说明与设置页说明。
- 加固脚本收进仓库 `scripts/harden.sh`（读 `keystore.properties`，
  加固后自动跑 `dexcheck.py` 与 `apksigner` 双重校验）。

加固结果（与 v0.2.0 同等强度，日志 `docs/build-logs/v0.3.0-hardening.log`）：

- `plain_mode=STRIPPED`，业务类 118 个全部剥离；明文 DEX 中业务类定义 **118 → 0**
- 抽空方法 1480 个，`code.bin` 192,768 字节
- `app_sign_sha256=e18c6326…`（绑定 Istaroth 证书）、`risk_flags=0x32`、`rasp_action=2`
- 产物 `PersonalVault_0.3.0_keysggg.apk`，33,395,583 字节
  SHA-256 `b6aea2f45d0a5366b7b344418a7f142c0dd648299b0c195d206041628fcab80f`

> ⚠️ 上述加固包**已搁置不交付**：用户决定「项目大体完成后再加固」。
> 且真机验证发现加固与否都会扫码闪退（见下），加固前必须先解决。

同批体验修复与新增（未发布）：

- **主题选择持久化**：皮肤与亮度写入 SharedPreferences，重启后保持（此前只在内存）。
- **修「切皮肤跳回主页」**：M3↔COUI 切换会换掉 `ProvideTheme` 这个 composable 函数，
  Compose 视其为不同调用点而重启整棵子树、清空 `remember` 的导航状态。
  用 `movableContentOf` 让内容连状态一起搬进新主题。
- **修「顶部一条颜色不一致」**：`contentSafePadding()` 让出的状态栏区域露的是窗口背景
  （跟系统浅色主题走）。改为整窗铺 `tokens.background`，并用
  `WindowCompat.InsetsController` 让状态栏/导航栏图标颜色跟随应用内明暗设置。
- **修扫码闪退**（真机崩溃日志定位）：R8 把 ML Kit 组件注册器的无参构造删了 ——
  注册器只被 manifest metadata 以字符串引用、靠反射实例化，R8 看不见。
  日志特征：`NoSuchMethodException: ...CommonComponentRegistrar.<init> []` →
  `BarcodeScanning.getClient()` 取到 null → 扫码页构造分析器 NPE。
  修复：`proguard-rules.pro` 加 `-keep class com.google.mlkit.** { *; }`。
- **崩溃日志导出**：`CrashReporter` 全局 UncaughtExceptionHandler 落盘堆栈+设备信息
  （`filesDir/crashlogs/`，最多 8 份），设置页「诊断」分区可导出（含本进程 logcat）/清除。
  本次扫码闪退就是靠它定位的。
- **密码多选删除**：列表长按进入多选，工具条提供 已选数量/全选/删除所选/退出，
  删除前有确认框；`VaultRepository.deleteMany` 一次 mutate 只落盘一次。
- **TOTP 导入补名称/服务商**：导入器重写为递归 JSON 扫描，覆盖 Aegis / 2FAS /
  andOTP / Bitwarden / 自家格式，新增 Google Authenticator 迁移二维码
  （`otpauth-migration://` protobuf 解码）；`Issuer:账号` 形式的 label 会拆分；
  同一密钥去重时保留名称最全的一条。
- **设置页引用项目折叠**：默认只展开前 3 条，其余「展开其余 N 项」。
- **开源许可证**：新增 `LICENSE`（Apache License 2.0，Copyright 2026 a39yile），
  README 同步声明。

---

## v0.2.0 (versionCode 6) — 2026-12-08 20:15

**阶段3 收尾 + 语言包文档 + R8 混淆 + XopProtector 加固**

功能变更：

- **验证码改为双击复制**：`combinedClickable(onDoubleClick=复制)`，
  单击只弹「双击卡片复制验证码」提示，避免滑动列表时误复制；列表上方有常驻提示
- **显式声明 ABI**：`ndk.abiFilters = armeabi-v7a / arm64-v8a / x86 / x86_64`。
  已验证 `lib/armeabi-v7a/libbarhopper_v3.so` 的 ELF `e_machine=0x28`（ARM 32 位），
  32 位设备上扫码可用

工程与安全：

- **release 开启 R8**（`isMinifyEnabled` + `isShrinkResources`），
  新增 `app/proguard-rules.pro`：保留数据模型字段名（否则已落盘 JSON 读不出来）、
  保留自有包类名（加固工具靠包前缀识别业务类）。包体 45.7MB → 30.0MB
- **XopProtector 0.8.6 加固**（Apache-2.0，纯本地）。
  发现并解决了「纯 Compose 项目默认加固不到 DEX」的问题：
  工具对含 `Landroidx/compose/` 的混合 DEX 会 `KEEP_FULL_UNPROTECTED`，
  把原始 DEX 整份留在包里，抽空方法数为 0。
  以 opt-in 开关 `--allow-compose-strip` 绕过该保护（不改默认行为）后：
  - `plain_mode=STRIPPED`，业务类 116 个全部剥离
  - 抽空方法 1447 个，`code.bin` 188KB，载荷 PDX1 加密
  - **明文 DEX 中业务类定义：116 → 0**；
    `personalvault_master_key`、Base32 字母表、`AES/GCM/NoPadding` 等特征串全部消失
  - 入口替换为壳 `ProxyApplication`；RASP + DEX/code/bitcode HMAC + 签名证书绑定
  - `--no-protect-so`：本项目无自研 native，保护 ML Kit 的 so 只有风险没有收益
- 详见 [docs/hardening.md](docs/hardening.md)（含根因、复现命令、校验方法、局限说明）

文档：

- 新增 [docs/language-pack.md](docs/language-pack.md)：语言包 JSON 完整写法
  （必填字段、`id` 正则、占位符规则、`\n` 换行、回退链、常见报错）
- `scripts/`：语言包生成与校验、DEX `class_defs` 校验、XopProtector 补丁脚本

产物（加固版，签名与既有安装一致，可覆盖安装不丢数据）：

- APK：33,276,799 字节
  SHA-256 `ea370b2be0969a2f9e6edab62e0f9996a85b83d393b80135c58df9d1baf10e13`
- 构建日志：`docs/build-logs/v0.2.0-build.log`、`v0.2.0-hardening.log`

> 加固只提高逆向成本，不等于不可破解；本项目仍未经独立安全审计，建议只放测试数据。

## v0.1.4 (versionCode 5) — 2026-12-08 19:25

**阶段3：TOTP / 2FA 验证码 + 多语言**

TOTP：

- `domain/Totp.kt` 实现 RFC 6238（HmacSHA1 / SHA256 / SHA512，6/8 位，自定义步长）
  与 RFC 4648 Base32 编解码，并支持 `otpauth://` 链接的解析与反向生成；
  已用 RFC 4226 附录 D、RFC 6238 附录 B 官方向量交叉验证
- 底部导航改为三个标签页：密码 / 验证码 / 工具
- 验证码列表：分组大号码、倒计时环（最后 5 秒转红）、预览下一个码、**双击卡片**复制（敏感剪贴板）；
  单击只弹手势提示、不复制，避免滑动列表时误触发；列表上方有常驻「双击复制」提示
- 添加方式：相机扫码（Camposer + ML Kit 条码识别，自动回填服务名/账号/密钥/参数）、
  手动录入（密钥自动去空格转大写 + 合法性校验 + 实时码预览）、随机生成密钥
- 高级项可调算法 / 位数 / 周期；周期非 30 秒时卡片上会标注
- 导入：本应用 JSON、Aegis 明文导出 JSON、任意含 `otpauth://` 的文本（Google Authenticator 导出文本）；
  导入自动去重并跳过非法密钥
- 导出：JSON / otpauth 链接清单，经 FileProvider 走系统分享；全程本地处理，密钥不出设备
- 存储格式升级为 `{version, passwords[], totp[]}`，与密码同库同密钥加密，
  **自动兼容**阶段2 的裸数组旧文件

多语言：

- 内置简体中文与 English，文案正本存于 `assets/locales/*.lang`
- 设置页可切换「跟随系统 / 简体中文 / English」，选择持久化，切换后界面即时重组无需重启
- 支持用户导入 JSON 语言包自行扩充语言：
  `{"id":"ja","name":"日本語","strings":{"key:vaultTitle":"保管庫"}}`；
  缺译条目按 导入包 → 中文 → 英文 → 原 key 逐级回退，可只翻译一部分；
  并提供英文全量模板导出便于自制
- 分类与档案默认名改为稳定标识存储（分类 `social` 而非「社交」），
  避免切换语言后已保存数据的筛选失效，并对历史中文值做兼容归一
- 补齐阶段2 遗留问题：密码相关 4 个页面原为硬编码中文，现已全部接入语言包

新增依赖：`io.github.ujizin:camposer[:code-scanner]:1.0.3`、`androidx.camera:camera-core:1.5.3`
（APK 因内置 ML Kit 条码模型由 28.8MB 增至 51.4MB）

ABI 支持：在 `defaultConfig.ndk.abiFilters` 显式声明
`armeabi-v7a / arm64-v8a / x86 / x86_64`，不再依赖默认行为。
已校验 `lib/armeabi-v7a/libbarhopper_v3.so`（ML Kit 条码识别，3.2MB）的 ELF `e_machine`
为 0x28（ARM 32 位）而非 0xB7（AArch64），即 32 位 ARM 设备上扫码可正常工作。

- 构建日志：`docs/build-logs/v0.1.4-build.log`
- APK：53,885,341 字节
  SHA-256 `03aa04457f7b8c63825e64413af4e9632ae9432f9672dba776fdc011a456713c`

## v0.1.3 (versionCode 4) — 2026-12-08 18:08

**阶段2：普通密码管理 + 多档案（独立密码库）**

- 密码条目 CRUD：名称/用户名/密码/网址/备注/分类/收藏/自定义字段（sensitive 可隐藏）
- 搜索、分类筛选、收藏过滤（收藏优先 + 更新时间倒序）
- 密码生成器（SecureRandom，长度 8–32，四类字符集保底+洗牌）与强度条
- 加密存储：整库 JSON → AES-256-GCM（Keystore）→ vault.enc；
  临时文件 + rename 原子写 + 一代备份；磁盘无明文
- 详情页敏感复制（ClipDescription.EXTRA_IS_SENSITIVE, API 33+）
- **多档案**：VaultManager 管理多个独立密码库，
  每档案独立加密文件 vault_<id>.enc + 独立 Keystore 密钥；
  支持切换/新建/重命名/删除（删档案即销毁密钥）；
  老单库数据自动迁移为「默认档案」
- 真机验证：双皮肤字体、挖孔避让、加密落盘、档案隔离均通过
- APK：28,842,343 字节
  SHA-256 `532adc289ddfbfef8a0977a3894c41bac0b03e4e4799e5930603dd2bba0b89d7`

## v0.1.2 (versionCode 3) — 2026-12-08 17:45

**修复：皮肤字体真正生效（一个皮肤一个字体）**

- 根因：自检页文字全部使用 M3 Text 组件，只读 M3 字体设置；
  注入给 COUI 的 OPPO TextStyles 不会被 M3 组件消费，导致切换皮肤字体不变。
- 修复：把字体纳入统一设计令牌 `DesignTokens.fontFamily`
  （M3 = Roboto，COUI = OPPO OPlusSans 3.0），
  页面所有文字显式使用 `tokens.fontFamily`，不再依赖组件库内部默认字体。
- 状态卡片新增当前字体名显示，便于验证。
- APK：28,694,707 字节
  SHA-256 `55dcee8b89e593cf1ccbd0d88581971b315c3f00020ef4c6fcb8266f5c4972ef`

## v0.1.1 (versionCode 1) — 2026-12-08 17:41

**新增：挖孔屏/全面屏适配 + 双皮肤字体（字体部分未生效，见 v0.1.2）**

- 新增 `SafeArea.kt`：统一安全区层（`ProvideSafeAreaInsets` / `LocalSafeAreaInsets` /
  `contentSafePadding()`），避让顶部居中挖孔/刘海/状态栏与底部手势导航条。
- 自检页底部显示当前顶部/底部安全区 dp 值。
- 打包 OPPO OPlusSans 3.0（9.1MB，含中文）与 Roboto Regular 字体，
  按皮肤注入（COUI→OPPO TextStyles，M3→Roboto Typography）。
- 已知问题：页面使用 M3 Text，COUI 字体注入未被消费（v0.1.2 修复）。
- APK：29,092,935 字节
  SHA-256 `80979b2ad440bf8d9983565e3f0ca55c0f05b577484b7baf892a2472d743c7cf`

## v0.1.0 (versionCode 1) — 2026-12-08 17:24

**阶段1：可运行基础工程 + 可扩展 UI 架构（M3 / COUI 双主题）**

- Kotlin + Jetpack Compose，Material 3 与 COUI 2.1.0 双主题运行时切换，
  支持浅色/深色/跟随系统。
- UI 可扩展架构：`DesignTokens`（统一设计令牌）+ `ThemeProvider` 接口 +
  `Material3ThemeProvider` / `COUIThemeProvider` 双实现 + `AppTheme` 入口。
  UI 层与业务/数据层分离，更换皮肤不影响核心逻辑。
- 主题引擎自检页（AppRoot）。
- 沙箱构建链打通（详见 docs/build-records.md）：
  - AGP 9.4.1 内置 Kotlin（无需 kotlin.android 插件）
  - 解决 AGP aapt2 daemon 在 qemu 下启动失败：替换 maven 缓存
    aapt2-linux.jar 为 qemu wrapper（含 chmod +x 修复解压权限）。
- APK：22,501,544 字节
  SHA-256 `6e4ea5d0679b97e2d12cff91c549ad63ebe882a93517458812215eb415c5f0e8`

---

## 路线图（需求基线）

~~阶段1 工程与 UI 架构~~ ✅ → ~~阶段2 普通密码管理 + 多档案~~ ✅ →
~~阶段3 TOTP/2FA~~ ✅（v0.2.0，真机验证通过）→ ~~多语言~~ ✅（内置中英 + 可导入语言包）→
~~R8 混淆 + XopProtector 加固~~ ✅（v0.2.0，真机验证通过）→
~~包名/签名重命名（`io.github.a39yile.keysggg` + Istaroth）与设置页项目地址~~ ✅（未发布）→
**阶段3.5 主密码 + Argon2id 密钥派生**（当前密钥仅由 Android Keystore 保护，
手机解锁后任何拿到设备的人都能看全部密码，是真实安全缺口；改存储格式需兼容迁移）→
阶段4 自动填充（Autofill / CredentialProvider）→
阶段6 Passkey → 阶段7 主题扩展 → 阶段8 安全测试与发布 →
WebDAV 加密同步（**已降低优先级，排到最后**；不再指定坚果云优先，实现时再定服务端）→
阶段9 主题扩展收尾。

> 顺序说明：主密码层建议排在 Autofill 之前——在没有主密码的情况下做自动填充，
> 等于把凭据更方便地喂给其它 App。

待办：

- v0.2.1 真机验证：能否安装启动、设置页「项目与开源」能否正常打开/复制链接

> 开发阶段仅使用测试数据。未经独立安全审查，请勿存放真实重要密码。