# 语言包（Language Pack）格式说明

Personal Vault 内置 **简体中文（zh-CN）** 与 **English（en）**。
除此之外，你可以用一个 UTF-8 的 `.json` 文件自行加入任何语言，
在「设置 → 语言 → 导入语言包」里选择该文件即可，**无需重新编译、无需重启**。

---

## 1. 最小可用示例

```json
{
  "id": "ja",
  "name": "日本語",
  "strings": {
    "key:vaultTitle": "パスワード",
    "key:tabTotp": "コード",
    "key:save": "保存"
  }
}
```

只有三个必填项：`id`、`name`、`strings`。**没翻译的条目会自动回退**
（顺序：你的语言包 → 内置中文 → 内置英文 → 键名本身），
所以可以只翻译你最在意的几条，先用起来再慢慢补。

## 2. 完整字段

| 字段 | 必填 | 说明 |
|------|------|------|
| `id` | ✅ | 语言代码，正则 `^[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8})?$`。如 `ja`、`fr`、`zh-TW`、`pt-BR`。**不能是 `zh-CN` 或 `en`**（内置语言不允许覆盖） |
| `name` | ✅ | 语言的**母语写法**，直接显示在语言选择列表里。如 `日本語`、`Français`、`한국어` |
| `strings` | ✅ | 键 → 译文的映射，至少一条。键必须以 `key:` 开头 |
| `author` | ❌ | 作者名，显示在「已导入语言包」列表里 |
| `version` | ❌ | 你自己的版本号，如 `1.0` |

导入后文件被保存到应用私有目录 `filesDir/locales/<id>.json`，
升级 App 不会丢失；在「已导入语言包」列表里点删除图标即可移除。
同 `id` 再次导入 = 覆盖更新。

## 3. 占位符（重要）

带占位符的条目**必须保持占位符的数量与类型**，否则运行时会显示异常。

| 键 | 原文 | 说明 |
|---|---|---|
| `key:copied` | `已复制%s` | `%s` = 被复制的字段名 |
| `key:createdAt` | `创建 %1$s · 更新 %2$s` | 位置参数，**顺序可随语言调整** |
| `key:importResult` | `导入完成：新增 %1$d 条，跳过 %2$d 条` | `%d` = 整数 |
| `key:totpNextCode` | `下一个：%s` | 下一个验证码 |
| `key:totpPeriodInfo` | `%d 秒刷新` | 周期秒数 |
| `key:deleteVaultTitle` | `删除档案「%s」？` | 档案名 |

- `%s` 字符串、`%d` 整数
- 需要调换语序时用位置参数：`%1$s`、`%2$s`
- 同一条里**不要混用** `%s` 与 `%1$s` 两种风格
- 想输出字面的百分号写 `%%`

## 4. 换行

值里写 `\n` 表示换行（两个字符：反斜杠 + n），运行时会被还原成真正的换行：

```json
"key:emptyTotp": "还没有 2FA 验证码\n点右下角扫码，或用菜单手动添加"
```

## 5. 键清单

全部键的中英对照见设备上的 `language-keys.md`
（`/sdcard/01/PersonalVault-0.2.1/`，随包附带；也可用 `scripts/gen-language-pack.py` 重新生成）。
也可以在 App 内「设置 → 语言 → **导出模板**」直接生成一份英文全量模板，
改完 `id` / `name` 和 `strings` 的值就是你的语言包。

几个容易忽略的动态键：

- 密码强度：`key:strength0` … `key:strength4`（很弱 → 很强）
- 内置分类：`key:cat.uncategorized` / `cat.social` / `cat.shopping` / `cat.finance` / `cat.work` / `cat.entertainment`

> 分类在数据里存的是**稳定 ID**（`social` 而不是「社交」），
> 所以切换语言不会让已保存条目的分类筛选失效；
> 你自己输入的分类名按原样显示，不受语言包影响。

## 6. 常见错误

| 报错 | 原因 |
|------|------|
| `id 必须是语言代码，如 ja、fr-CA` | `id` 不符合正则（例如写了 `Japanese`、`ja_JP`） |
| `缺少 name 字段` | 没写 `name` 或为空 |
| `strings 为空` | `strings` 是 `{}` |
| `「en」是内置语言，无需导入` | 想覆盖内置语言；请换一个 `id` |
| 导入后界面没变化 | 键名拼错（必须以 `key:` 开头且与清单完全一致），未命中时静默回退 |

## 7. 校验建议

导入前用任意 JSON 校验器确认文件合法（注意**不要有 BOM、不要用 GBK**）。
命令行快速自检：

```sh
python3 -c "import json;d=json.load(open('my-lang.json',encoding='utf-8'));print(d['id'],d['name'],len(d['strings']))"
```
