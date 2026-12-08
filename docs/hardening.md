# APK 加固（XopProtector）

工具：[xopJack/XopProtector](https://github.com/xopJack/XopProtector) 0.8.6（Apache-2.0，纯本地处理，不上传 APK）。
提供 DEX 加密（PDX1）、方法抽空 / VMP、原生壳、RASP（反调试 / Frida / Xposed 扫描）、完整性 HMAC、签名证书绑定。

---

## 1. 为什么不能直接加固

**XopProtector 对本项目（纯 Jetpack Compose）默认加固不到 DEX。**

`packer/.../DexClassSplit.java` 里有一条硬编码保护：

```java
static final String[] DEXPOOL_FRAGILE_PREFIXES = { "Landroidx/compose/" };
```

逻辑是：一个 DEX 里既有业务类又有 Compose 类时，用 DexPool 重写剔除业务类
历史上会触发 `IncompatibleClassChangeError`，于是工具**保守地把整个原始 DEX 原样保留**
（`KEEP_FULL_UNPROTECTED`），只在加密载荷里放一份副本。

后果（实测）：

```
[XOP-DEX-SPLIT] classes3.dex plain=10504 business=486 plain_mode=KEEP_FULL_UNPROTECTED
WARN: unprotected plain DEX (business may remain in APK root)
Hollowed classes3.dex methods=0
Wrote empty code.bin v4 (0 hollow methods)
```

即：**抽空方法数 0，业务代码 100% 仍以明文留在 APK 里**。
直接 `unzip` 读 `classes4.dex` 就能看到 `CryptoManager`、Keystore 别名
`personalvault_master_key`、Base32 字母表、`AES/GCM/NoPadding`。
换 `--profile aggressive` 也无效——fragile 判定优先于 profile。

## 2. 解决方案

### 2.1 先开 R8（`app/build.gradle.kts` release 块）

```kotlin
isMinifyEnabled = true
isShrinkResources = true
```

规则见 [`app/proguard-rules.pro`](../app/proguard-rules.pro)。要点：

- **必须保留数据模型的字段名**：`vault.enc` 内部 JSON 用字段名作 key，
  改名会导致已落盘的老数据读不出来。
- **保留自有包的类名**（`-keep class io.github.a39yile.keysggg.** { *; }`）：
  XopProtector 靠 applicationId 包前缀识别业务类。R8 默认把类抹平成
  根包短名（`La00;`），实测会让工具只认出 21 个业务类、加固退化。
  这些类名随后会被整类剥离加密，所以留名不构成静态泄露。

效果：包体 45.7MB → 30.0MB，三方库全部混淆。

### 2.2 给工具加一个显式开关（不改默认行为）

在源码里新增 opt-in 开关，而不是删掉那条保护：

- `DexClassSplit.ALLOW_COMPOSE_STRIP`（默认 `false`）
- CLI `--allow-compose-strip`

补丁脚本：`scripts/patch-xop-allow-compose-strip.py`（本仓库 docs 附带说明）。
构建（`:packer` 是纯 Java 模块，不需要 NDK）：

```sh
gradle :packer:jar     # → packer/build/libs/protector-packer-0.8.6.jar
```

> 风险自留：绕过该保护意味着 Compose 类会被 DexPool 重写，
> 存在 `IncompatibleClassChangeError` 的可能，**必须真机验证**。
>
> **v0.2.0 实测结论：真机运行正常**，未出现 `IncompatibleClassChangeError`；
> 壳解密还原、1447 个抽空方法回填、RASP 均未导致启动异常，
> 既有加密档案可正常读取。该方案在本项目（Compose BOM 2026.09.00 / AGP 9.4.1 /
> minSdk 26 / targetSdk 37）上可用；换 Compose 版本或升级工具后仍需重测。

### 2.3 加固命令（可复现）

壳产物（`shell-files/`）可直接从官方 Windows 便携包里取，
里面就是跨平台的 `protector-packer.jar` + 4 个 ABI 的 `libprotector.so`，
不必在本机跑 NDK 构建：

```sh
sh scripts/harden.sh app/build/outputs/apk/release/app-release.apk \
  /abs/path/PersonalVault_0.3.0_keysggg.apk
```

`scripts/harden.sh` 展开后等价于（v0.3.0 起包名与签名都已变更）：

```sh
java -jar protector-packer.jar app-release.apk \
  -o /abs/path/PersonalVault_0.3.0_keysggg.apk \
  --shell-dir shell-files \
  --profile aggressive \
  --hollow-prefix Lio/github/a39yile/keysggg/ \
  --allow-compose-strip \
  --no-protect-so \
  --keystore keystore/Istaroth.jks --alias istharoth \
  --storepass Istaroth --keypass Istaroth
```

参数说明：

| 参数 | 原因 |
|------|------|
| `--no-protect-so` | 本项目没有自研 native 代码，只有 ML Kit 的 `libbarhopper_v3.so`。保护它没有收益，却有让扫码崩溃的风险 |
| `-o` 用**绝对路径** | 工具 bug：输出名不含目录时 `getParentFile()` 为 null，最后一步 NPE |
| `--keystore` 必给 | 未签名输入没有 Signing Block，工具取不到证书指纹会抛 `No APK Signing Block` |
| 用 **Istaroth keystore** | 与 Gradle 构建同一把密钥（见 README「签名」）。壳会把该证书指纹写进 `app_sign_sha256` 做运行时绑定，**换成别的密钥签名，加固包会拒绝启动** |
| `--hollow-prefix` | 必须跟 applicationId 一致（v0.3.0 = `Lio/github/a39yile/keysggg/`）。改包名忘了改这里，业务类就不会被抽空 |

> v0.2.0 及之前用的是 `~/.android/debug.keystore`（`alias=androiddebugkey`），
> 那时是为了「与设备已装版本同证书 → 覆盖安装不丢数据」。
> v0.3.0 包名与签名一起换了，本来就无法覆盖安装，故不再沿用 debug keystore。


## 3. 加固效果（v0.2.0 实测）

```
[XOP-DEX-SPLIT] classes.dex plain=4938 business=116 plain_mode=STRIPPED
Hollowed classes.dex methods=1447
Wrote code.bin v4 size=188290
Encrypted dexes.zip as PDX1 size=60164
```

用自写 DEX 解析器直接统计 `class_defs`（区分「类定义」与「字符串池里的类型引用」）：

| | 明文 DEX 中的业务类定义 |
|---|---|
| 未加固（R8 release） | **116** |
| 加固后 | **0** |

敏感特征串在明文 DEX 中全部消失：
`personalvault_master_key`、`ABCDEFGHIJKLMNOPQRSTUVWXYZ234567`、
`AES/GCM/NoPadding`、`AndroidKeyStore`、`otpauth://totp/`、`CryptoManager`。

> 注意：`grep` 仍能在 dex 里搜到 41 个 `Lcom/personalvault/...` 字符串，
> 那是**字符串池中的类型引用**（如清单必须引用的 `MainActivity`），
> `class_defs` 里已无业务类定义。判断加固是否生效必须看类定义，不能只 grep。

其它：入口替换为 `com.yqsh.protector.shell.ProxyApplication` + `ProxyComponentFactory`；
`risk_flags=0x32`、`rasp_action=2`、`app_sign_sha256` 绑定签名证书；
DEX / code / methods / bitcode 均带 HMAC。
体积 30.0MB → 28.7MB（业务 DEX 转入压缩加密载荷）。

## 4. 校验方法

```sh
# 1) 签名与 ABI
java -jar $SDK/build-tools/37.0.0/lib/apksigner.jar verify --print-certs out.apk
aapt2 dump badging out.apk | grep -E "native-code|versionName"

# 2) 明文 DEX 里是否还有业务类定义（关键判据）
unzip -o out.apk "classes*.dex" -d /tmp/chk
python3 scripts/dexcheck.py     # 解析 class_defs，输出业务类定义数
```

沙箱注意：`apksigner` 的 qemu 包装对**脚本型** `apksigner.orig` 会报
`Exec format error`，直接用 `build-tools/*/lib/apksigner.jar` 跑即可；
`dexdump` 在本沙箱不可用（Illegal instruction），故用自写解析器。

## 5. 局限（不要过度宣传）

- 加固只提高逆向成本，**不等于不可破解**；壳最终要在设备上解密还原。
- 三方库（Compose / AndroidX / Kotlin / ML Kit）仍是明文，这是刻意的启动性能取舍。
- 本项目尚未做独立安全审计；主密码 / Argon2id 层仍未实现，
  密钥目前仅由 Android Keystore 保护。**仍建议只放测试数据。**
