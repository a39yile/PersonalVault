import re, sys

# ---------- 1) DexClassSplit：加开关 ----------
p = 'packer/src/main/java/com/yqsh/protector/packer/DexClassSplit.java'
s = open(p, encoding='utf-8').read()

anchor = '    static final String[] DEXPOOL_FRAGILE_PREFIXES = {'
assert anchor in s, "anchor missing"
s = s.replace(anchor, '''    /**
     * Opt-in escape hatch (CLI: --allow-compose-strip).
     *
     * When true, the DexPool-fragile guard is bypassed so a mixed DEX is STRIPPED
     * of business classes instead of being retained verbatim (KEEP_FULL_UNPROTECTED).
     * Without this, a pure-Jetpack-Compose app never gets DEX encryption at all,
     * because every DEX contains Landroidx/compose/ types.
     * Known risk the guard exists for: DexPool rewrite of interface-vs-class
     * hierarchies can throw IncompatibleClassChangeError on device.
     */
    public static volatile boolean ALLOW_COMPOSE_STRIP = false;

''' + anchor, 1)

old = '''    static boolean isDexPoolFragileType(String typeDescriptor) {
        if (typeDescriptor == null) {
            return false;
        }'''
new = '''    static boolean isDexPoolFragileType(String typeDescriptor) {
        if (typeDescriptor == null) {
            return false;
        }
        if (ALLOW_COMPOSE_STRIP) {
            return false;
        }'''
assert old in s
s = s.replace(old, new, 1)
open(p, 'w', encoding='utf-8').write(s)
print("patched DexClassSplit.java")

# ---------- 2) PackerMain：解析参数 ----------
p2 = 'packer/src/main/java/com/yqsh/protector/packer/PackerMain.java'
t = open(p2, encoding='utf-8').read()
old2 = '''            } else if ("--protect-so".equals(args[i])) {'''
new2 = '''            } else if ("--allow-compose-strip".equals(args[i])) {
                DexClassSplit.ALLOW_COMPOSE_STRIP = true;
                System.out.println("XOP: --allow-compose-strip ON (DexPool fragile guard bypassed;"
                        + " business classes are stripped from root DEX)");
            } else if ("--protect-so".equals(args[i])) {'''
assert old2 in t, "protect-so anchor missing"
t = t.replace(old2, new2, 1)

# usage 文本里补一行
oldu = '            + "[--protect-so|--no-protect-so] "'
newu = '            + "[--allow-compose-strip] [--protect-so|--no-protect-so] "'
if oldu in t:
    t = t.replace(oldu, newu, 1)
    print("usage line updated")
else:
    print("WARN: usage line anchor not found (cosmetic only)")

open(p2, 'w', encoding='utf-8').write(t)
print("patched PackerMain.java")
