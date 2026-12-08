#!/usr/bin/env python3
"""从 assets/locales/*.lang 生成可导入的语言包 JSON（模板 + 示例 + 键清单）。"""
import json, os, re, sys

ROOT = '/var/minis/workspace/PersonalVault'
LOC = os.path.join(ROOT, 'app/src/main/assets/locales')
OUT = '/var/minis/mounts/01/PersonalVault-0.2.1'

def parse(path):
    d = {}
    for line in open(path, encoding='utf-8'):
        l = line.strip()
        if not l or l.startswith('#'):
            continue
        i = l.find('=')
        if i > 0:
            d[l[:i].strip()] = l[i + 1:].strip()
    return d

en = parse(os.path.join(LOC, 'en.lang'))
zh = parse(os.path.join(LOC, 'zh-CN.lang'))
keys = [k for k in en if not k.startswith('meta:')]

# 1) 全量英文模板（用户逐条翻译后导入）
template = {
    "id": "xx",
    "name": "My language（母语写法，如 日本語）",
    "author": "你的名字",
    "version": "1.0",
    "strings": {k: en[k] for k in keys},
}
p1 = os.path.join(OUT, 'language-template.json')
open(p1, 'w', encoding='utf-8').write(json.dumps(template, ensure_ascii=False, indent=2))

# 2) 日语示例：演示「只翻译一部分也能用」（其余自动回退中文→英文）
example = {
    "id": "ja",
    "name": "日本語",
    "author": "example",
    "version": "1.0",
    "strings": {
        "key:vaultTitle": "パスワード",
        "key:addPassword": "パスワードを追加",
        "key:tabPasswords": "パスワード",
        "key:tabTotp": "コード",
        "key:tabTools": "ツール",
        "key:totpTitle": "認証コード",
        "key:totpScan": "QRコードをスキャン",
        "key:totpDoubleTapHint": "カードをダブルタップでコピー",
        "key:totpNextCode": "次: %s",
        "key:copied": "%s をコピーしました",
        "key:save": "保存",
        "key:cancel": "キャンセル",
        "key:delete": "削除",
        "key:language": "言語",
        "key:strength0": "非常に弱い",
        "key:strength1": "弱い",
        "key:strength2": "普通",
        "key:strength3": "強い",
        "key:strength4": "非常に強い",
        "key:cat.uncategorized": "未分類",
        "key:cat.social": "SNS",
        "key:cat.shopping": "ショッピング",
        "key:cat.finance": "金融",
        "key:cat.work": "仕事",
        "key:cat.entertainment": "娯楽",
    },
}
p2 = os.path.join(OUT, 'language-pack-example-ja.json')
open(p2, 'w', encoding='utf-8').write(json.dumps(example, ensure_ascii=False, indent=2))

# 3) 键清单（中英对照，便于人工核对）
p3 = os.path.join(OUT, 'language-keys.md')
rows = ["# 内置文案键清单", "", f"共 {len(keys)} 个键。语言包 JSON 的 `strings` 用这些键。", "",
        "| 键 | 中文 | English | 占位符 |", "|---|---|---|---|"]
for k in keys:
    ph = ' '.join(sorted(set(re.findall(r'%\d*\$?[sd]', en[k])))) or ''
    esc = lambda s: s.replace('|', '\\|').replace('\n', '<br>')
    rows.append(f"| `{k}` | {esc(zh.get(k,''))} | {esc(en[k])} | {ph} |")
open(p3, 'w', encoding='utf-8').write('\n'.join(rows) + '\n')

for p in (p1, p2, p3):
    print(os.path.basename(p), os.path.getsize(p), 'bytes')
print('keys:', len(keys))
