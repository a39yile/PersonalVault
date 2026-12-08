import re, json, sys

def parse(path):
    d, order, dups = {}, [], []
    for raw in open(path, encoding='utf-8'):
        l = raw.strip()
        if not l or l.startswith('#'):
            continue
        i = l.find('=')
        if i <= 0:
            print(f"  BAD LINE in {path}: {raw!r}"); continue
        k, v = l[:i].strip(), l[i+1:].strip()
        if k in d: dups.append(k)
        d[k] = v
        order.append(k)
    return d, dups

zh, dups_zh = parse('zh-CN.lang')
en, dups_en = parse('en.lang')
print(f"zh={len(zh)} en={len(en)} dups: zh={dups_zh} en={dups_en}")

# 1) key 集合一致
kz, ke = set(zh) - {'meta:name'}, set(en) - {'meta:name'}
print("only in zh:", sorted(kz - ke) or "none")
print("only in en:", sorted(ke - kz) or "none")

# 2) 占位符数量/类型一致
def ph(s):
    pos = sorted(re.findall(r'%(\d+)\$', s))
    plain = len(re.findall(r'(?<!\d)%[sd]', s))
    return (tuple(pos), plain)
bad = 0
for k in sorted(kz & ke):
    a, b = ph(zh[k]), ph(en[k])
    # 允许中英顺序差异：分别统计位置参数与顺序参数
    pa = len(re.findall(r'%\d\$[sd]|%[sd]', zh[k]))
    pb = len(re.findall(r'%\d\$[sd]|%[sd]', en[k]))
    if pa != pb:
        print(f"  PLACEHOLDER COUNT MISMATCH {k}: zh={zh[k]!r}({pa}) en={en[k]!r}({pb})")
        bad += 1
print(f"placeholder mismatches: {bad}")

# 3) 位置参数一致性（要么都用 %1$s 风格，要么都用 %s）
for k in sorted(kz & ke):
    za = bool(re.search(r'%\d\$', zh[k])); ea = bool(re.search(r'%\d\$', en[k]))
    if za != ea:
        print(f"  STYLE MISMATCH {k}: zh={zh[k]!r} en={en[k]!r}")

# 4) 值里含 '=' 的行（自定义解析按第一个 = 切分，需确认没被截断）
for name, d, path in (('zh', zh, 'zh-CN.lang'), ('en', en, 'en.lang')):
    for k, v in d.items():
        if '=' in v:
            print(f"  {name} value contains '=': {k} -> {v!r}")

# 5) 模拟用户导入日语包（文档里给的格式），验证 merge + 回退链
user = {
    "id": "ja",
    "name": "日本語",
    "author": "tester",
    "strings": {
        "key:vaultTitle": "パスワード",
        "key:addPassword": "追加",
        "key:tabTotp": "コード",
        "key:cat.social": "SNS",
    },
}
json.dumps(user)  # 必须是合法 JSON

table = user["strings"]
def lookup(key, eff="ja"):
    if eff in ("ja",):  # imported pack
        if key in table: return table[key]
    if eff == "zh-CN" and key in zh: return zh[key]
    if key in zh: return zh[key]      # 内置中文回退
    if key in en: return en[key]      # 内置英文回退
    return key.replace("key:", "", 1)

cases = {
    "key:vaultTitle": "パスワード",       # 用户翻译
    "key:tabPasswords": zh["key:tabPasswords"],  # 未翻译 -> 回退中文
    "key:unknownThing": "unknownThing",   # 完全未知 -> 去掉前缀
}
ok = True
for k, want in cases.items():
    got = lookup(k)
    mark = "OK" if got == want else "FAIL"
    if got != want: ok = False
    print(f"  [{mark}] {k} -> {got!r} (expect {want!r})")

print("\n=== 语言包自测", "全部通过 ===" if ok else "有失败 ===")
sys.exit(0 if ok and bad == 0 else 1)
