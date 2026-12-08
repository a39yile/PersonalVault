# 更新日志（Changelog）

Personal Vault — Android 优先的个人密码管理器。
全部版本在 Android 手机上的 Linux 沙箱（PRoot/Alpine, aarch64）内直接构建。

---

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

阶段2 普通密码管理（进行中）→ 阶段3 TOTP → 阶段4 自动填充 →
阶段5 WebDAV 同步（坚果云优先）→ 阶段6 Passkey → 阶段7 主题扩展 → 阶段8 安全测试与发布。

> 开发阶段仅使用测试数据。未经独立安全审查，请勿存放真实重要密码。