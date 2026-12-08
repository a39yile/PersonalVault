#!/usr/bin/env python3
"""直接解析 DEX 的 class_defs，统计真正定义的类（而不是字符串池里的类型引用）。"""
import struct, sys, glob

def uleb128(b, off):
    r = 0; s = 0
    while True:
        x = b[off]; off += 1
        r |= (x & 0x7f) << s
        if not (x & 0x80): return r, off
        s += 7

def parse(path):
    b = open(path, 'rb').read()
    if b[:4] not in (b'dex\n', b'dex\x00'): return None
    string_ids_size, string_ids_off = struct.unpack_from('<II', b, 56)
    type_ids_size, type_ids_off     = struct.unpack_from('<II', b, 64)
    class_defs_size, class_defs_off = struct.unpack_from('<II', b, 96)

    strings = []
    for i in range(string_ids_size):
        off = struct.unpack_from('<I', b, string_ids_off + i * 4)[0]
        n, p = uleb128(b, off)
        strings.append(b[p:p + n * 3].split(b'\x00')[0].decode('utf-8', 'replace'))

    types = [strings[struct.unpack_from('<I', b, type_ids_off + i * 4)[0]]
             for i in range(type_ids_size)]

    defined = []
    for i in range(class_defs_size):
        idx = struct.unpack_from('<I', b, class_defs_off + i * 32)[0]
        defined.append(types[idx])
    return defined

# 业务类描述符前缀：默认取当前 applicationId，也可用第一个参数覆盖
pref = sys.argv[1] if len(sys.argv) > 1 else 'Lio/github/a39yile/keysggg/'
if not pref.startswith('L'):
    pref = 'L' + pref.replace('.', '/')
if not pref.endswith('/'):
    pref += '/'
print(f"业务类前缀: {pref}\n")
total_biz = 0
for f in sorted(glob.glob('classes*.dex')):
    d = parse(f)
    if d is None:
        print(f"{f}: 非标准 dex（可能已加密）"); continue
    biz = [t for t in d if t.startswith(pref)]
    total_biz += len(biz)
    print(f"{f}: 定义类总数={len(d):6d}  业务类定义={len(biz):3d}")
    if biz:
        for t in sorted(biz)[:6]:
            print("      ", t)
print(f"\n明文 DEX 中业务类定义合计: {total_biz}")
