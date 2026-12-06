#!/usr/bin/env python3
# Применяет правки мода к исходникам Telegram. Ничего не ломает: если место не найдено, пишет об этом в отчёт и идёт дальше.
import os
import re

ROOT = os.getcwd()
SRC = os.path.join(ROOT, "TMessagesProj", "src", "main", "java")
REPORT = []


def log(msg):
    print(msg)
    REPORT.append(msg)


def java_files(sub=""):
    base = os.path.join(SRC, sub) if sub else SRC
    for d, _, fs in os.walk(base):
        for f in fs:
            if f.endswith(".java"):
                yield os.path.join(d, f)


def read(p):
    with open(p, "r", encoding="utf-8") as fh:
        return fh.read()


def write(p, s):
    with open(p, "w", encoding="utf-8") as fh:
        fh.write(s)


MODCONFIG = r"""package org.telegram.messenger;

import android.content.Context;

import org.json.JSONObject;
import org.telegram.messenger.utils.tlutils.AmountUtils;
import org.telegram.tgnet.TLRPC;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;

/** Настройки мода. Файл mod.json лежит в Android/data/<пакет>/files/ и перечитывается сам. */
public class ModConfig {

    private static final String DEFAULT = "{\n"
            + "  \"enabled\": true,\n"
            + "  \"verified\": true,\n"
            + "  \"phone_on\": true,\n"
            + "  \"phone\": \"+888 0123 4567\",\n"
            + "  \"username_on\": true,\n"
            + "  \"username\": \"nft\",\n"
            + "  \"balance_on\": true,\n"
            + "  \"stars\": 100000,\n"
            + "  \"gram\": 100\n"
            + "}\n";

    private static volatile JSONObject cfg;
    private static volatile long lastCheck;
    private static volatile long lastModified = -1;

    private static JSONObject load() {
        long now = System.currentTimeMillis();
        JSONObject c = cfg;
        if (c != null && now - lastCheck < 2000) {
            return c;
        }
        lastCheck = now;
        try {
            Context ctx = ApplicationLoader.applicationContext;
            File dir = ctx != null ? ctx.getExternalFilesDir(null) : null;
            if (dir != null) {
                File f = new File(dir, "mod.json");
                if (!f.exists()) {
                    FileOutputStream out = new FileOutputStream(f);
                    out.write(DEFAULT.getBytes(StandardCharsets.UTF_8));
                    out.close();
                }
                if (cfg == null || f.lastModified() != lastModified) {
                    FileInputStream in = new FileInputStream(f);
                    ByteArrayOutputStream buf = new ByteArrayOutputStream();
                    byte[] tmp = new byte[4096];
                    int n;
                    while ((n = in.read(tmp)) > 0) {
                        buf.write(tmp, 0, n);
                    }
                    in.close();
                    cfg = new JSONObject(new String(buf.toByteArray(), StandardCharsets.UTF_8));
                    lastModified = f.lastModified();
                }
            }
        } catch (Throwable ignore) {
        }
        if (cfg == null) {
            try {
                cfg = new JSONObject(DEFAULT);
            } catch (Throwable ignore) {
                cfg = new JSONObject();
            }
        }
        return cfg;
    }

    private static boolean on(String key) {
        JSONObject c = load();
        return c.optBoolean("enabled", true) && c.optBoolean(key, true);
    }

    public static boolean verified() {
        try {
            return on("verified");
        } catch (Throwable t) {
            return false;
        }
    }

    public static String username() {
        try {
            if (!on("username_on")) {
                return null;
            }
            String u = load().optString("username", "");
            while (u.startsWith("@")) {
                u = u.substring(1);
            }
            return u.isEmpty() ? null : u;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Если orig это твой настоящий номер, вернёт подменённый, иначе null. */
    public static String phone(String orig) {
        try {
            if (orig == null || !on("phone_on")) {
                return null;
            }
            String fake = load().optString("phone", "");
            if (fake.isEmpty()) {
                return null;
            }
            String digits = orig.replaceAll("\\D", "");
            if (digits.isEmpty()) {
                return null;
            }
            TLRPC.User u = UserConfig.getInstance(UserConfig.selectedAccount).getCurrentUser();
            if (u == null || u.phone == null) {
                return null;
            }
            String own = u.phone.replaceAll("\\D", "");
            return own.equals(digits) ? fake : null;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Баланс кошелька (плашка «Баланс» в профиле), в нано-GRAM. */
    public static long walletBalance(long real) {
        try {
            if (!on("balance_on")) {
                return real;
            }
            return (long) (load().optDouble("gram", 100) * 1000000000d);
        } catch (Throwable t) {
            return real;
        }
    }

    /** Баланс в виде AmountUtils.Amount (нано-единицы: и звёзды, и GRAM). */
    public static AmountUtils.Amount balanceAmount(AmountUtils.Amount a) {
        try {
            if (a == null || !on("balance_on")) {
                return a;
            }
            JSONObject c = load();
            boolean ton = a.currency == AmountUtils.Currency.TON;
            long nano = ton ? (long) (c.optDouble("gram", 100) * 1000000000d) : c.optLong("stars", 100000) * 1000000000L;
            return AmountUtils.Amount.fromNano(nano, a.currency);
        } catch (Throwable t) {
            return a;
        }
    }

    /** Подменяет сумму в объекте баланса (звёзды или GRAM/TON) и возвращает тот же объект. */
    public static <T> T balance(T amount, boolean ton) {
        try {
            if (amount == null || !on("balance_on")) {
                return amount;
            }
            boolean isTon = ton || amount.getClass().getSimpleName().contains("Ton");
            JSONObject c = load();
            long value;
            if (isTon) {
                value = (long) (c.optDouble("gram", 100) * 1000000000d);
            } else {
                value = c.optLong("stars", 100000);
            }
            Field f = amount.getClass().getField("amount");
            f.setLong(amount, value);
            try {
                amount.getClass().getField("nanos").setInt(amount, 0);
            } catch (Throwable ignore) {
            }
        } catch (Throwable ignore) {
        }
        return amount;
    }
}
"""


def add_modconfig():
    d = os.path.join(SRC, "org", "telegram", "messenger")
    if not os.path.isdir(d):
        log("ERROR: нет папки " + d + " (исходники не там?)")
        return False
    write(os.path.join(d, "ModConfig.java"), MODCONFIG)
    log("OK: ModConfig.java добавлен")
    return True


def patch_phone():
    files = [p for p in java_files() if os.path.basename(p) == "PhoneFormat.java"]
    if not files:
        log("NOT FOUND: PhoneFormat.java")
        return
    pat = re.compile(r"public\s+String\s+format\s*\(\s*String\s+(\w+)\s*\)\s*\{")
    for p in files:
        s = read(p)
        if "ModConfig.phone" in s:
            log("SKIP: номер уже пропатчен")
            return
        m = pat.search(s)
        if not m:
            log("NOT FOUND: format(String) в " + p)
            for i, line in enumerate(s.splitlines()):
                if " format(" in line:
                    log("   candidate: " + line.strip())
            continue
        inj = (m.group(0) + "\n        { String __m = org.telegram.messenger.ModConfig.phone(" + m.group(1)
               + "); if (__m != null) return __m; }\n")
        write(p, s[:m.start()] + inj + s[m.end():])
        log("OK: номер (PhoneFormat.format)")
        return


def patch_username():
    files = [p for p in java_files() if os.path.basename(p) == "UserObject.java"]
    if not files:
        log("NOT FOUND: UserObject.java")
        return
    pat = re.compile(r"public\s+static\s+String\s+getPublicUsername\s*\(\s*(?:final\s+)?TLRPC\.User\s+(\w+)\s*(?:,[^)]*)?\)\s*\{")
    for p in files:
        s = read(p)
        if "ModConfig.username" in s:
            log("SKIP: юзернейм уже пропатчен")
            return
        count = [0]

        def rep(m):
            count[0] += 1
            u = m.group(1)
            return (m.group(0) + "\n        if (" + u + " != null && " + u + ".self) { String __u = org.telegram.messenger.ModConfig.username(); if (__u != null) return __u; }\n")

        s2 = pat.sub(rep, s)
        if count[0]:
            write(p, s2)
            log("OK: юзернейм (getPublicUsername x%d)" % count[0])
        else:
            log("NOT FOUND: getPublicUsername(TLRPC.User ...) в UserObject")
            for i, line in enumerate(s.splitlines()):
                if "getPublicUsername" in line:
                    log("   candidate: " + line.strip())


def patch_verified():
    pats = [
        (re.compile(r"((?:this\.)?verified\s*=\s*)\(\s*flags\s*&\s*131072\s*\)\s*!=\s*0\s*;"),
         "((flags & 131072) != 0)"),
        (re.compile(r"((?:this\.)?verified\s*=\s*)hasFlag\(\s*flags\s*,\s*FLAG_17\s*\)\s*;"),
         "hasFlag(flags, FLAG_17)"),
    ]
    done = 0
    seen = []
    for p in java_files(os.path.join("org", "telegram", "tgnet")):
        s = read(p)
        if ("131072" not in s and "FLAG_17" not in s) or "ModConfig.verified" in s:
            continue
        hits = []
        for pat, base in pats:
            for m in pat.finditer(s):
                cls = None
                for cm in re.finditer(r"\bclass\s+(\w+)\b", s[:m.start()]):
                    cls = cm.group(1)
                seen.append((os.path.basename(p), cls))
                if cls == "TL_user":
                    hits.append((m.start(), m.end(), m.group(1) + base + " || (self && org.telegram.messenger.ModConfig.verified());"))
        if hits:
            hits.sort()
            out, last = [], 0
            for a, b, text in hits:
                out.append(s[last:a])
                out.append(text)
                last = b
            out.append(s[last:])
            write(p, "".join(out))
            done += len(hits)
    if done:
        log("OK: галочка (TL_user x%d)" % done)
    else:
        log("NOT FOUND: verified в TL_user. Найдено в классах: " + ", ".join("%s:%s" % x for x in seen[:12]))


def patch_balance():
    files = [p for p in java_files() if os.path.basename(p) == "StarsController.java"]
    if not files:
        log("NOT FOUND: StarsController.java")
        return
    hdr = re.compile(
        r"(?P<ann>(?:@\w+\s+)*)(?P<mods>(?:(?:public|private|protected|static|final)\s+)*)"
        r"(?P<ret>[\w.]*Amount)\s+(?P<name>\w*[bB]alance\w*)\s*\((?P<params>[^)]*)\)\s*\{")
    for p in files:
        s = read(p)
        if "__modorig" in s:
            log("SKIP: баланс уже пропатчен")
            return
        names = []

        def rep(m):
            name = m.group("name")
            params = m.group("params").strip()
            args = []
            ton = "true" if "Ton" in name else "false"
            if params:
                for part in params.split(","):
                    toks = re.sub(r"@\w+\s*", "", part).replace("final ", "").split()
                    if len(toks) >= 2:
                        args.append(toks[-1])
                        if toks[-2] == "boolean" and "ton" in toks[-1].lower():
                            ton = toks[-1]
            names.append(name)
            mods = m.group("mods")
            ret = m.group("ret")
            if ret.endswith("Amount") and not ret.endswith("StarsAmount"):
                call = "org.telegram.messenger.ModConfig.balanceAmount(" + name + "__modorig(" + ", ".join(args) + "))"
            else:
                call = "org.telegram.messenger.ModConfig.balance(" + name + "__modorig(" + ", ".join(args) + "), " + ton + ")"
            wrapper = ((m.group("ann") or "") + mods + ret + " " + name + "(" + params + ") { return " + call + "; }\n    ")
            orig = mods + ret + " " + name + "__modorig(" + params + ") {"
            return wrapper + orig

        s2 = hdr.sub(rep, s)
        if names:
            write(p, s2)
            log("OK: баланс (" + ", ".join(names) + ")")
        else:
            log("NOT FOUND: методы *Balance* с типом *Amount в StarsController")
            for i, line in enumerate(s.splitlines()):
                if "alance(" in line and ("public" in line or "private" in line):
                    log("   candidate: " + line.strip())


def patch_user_username():
    inj = ("\n            if (self) { String __u = org.telegram.messenger.ModConfig.username(); if (__u != null) { username = __u; "
           "if (usernames != null) { for (int __i = 0; __i < usernames.size(); __i++) { TL_username __x = usernames.get(__i); "
           "if (__x != null && __x.active) { __x.username = __u; break; } } } } }\n        ")
    for p in java_files(os.path.join("org", "telegram", "tgnet")):
        s = read(p)
        m = re.search(r"public\s+static\s+class\s+TL_user\s+extends\s+User\s*\{", s)
        if not m:
            continue
        if "ModConfig.username" in s[m.end():m.end() + 20000]:
            log("SKIP: юзернейм в TL_user уже пропатчен")
            return
        nxt = re.search(r"\n\s*public\s+static\s+(?:abstract\s+)?class\s+\w+", s[m.end():])
        end = m.end() + (nxt.start() if nxt else len(s) - m.end())
        region = s[m.end():end]
        rp = re.search(r"public\s+void\s+readParams\s*\([^)]*\)\s*\{", region)
        if not rp:
            log("NOT FOUND: readParams в TL_user")
            return
        i, depth, n = rp.end(), 1, len(region)
        while i < n and depth > 0:
            c = region[i]
            if c == '"' or c == "'":
                q = c
                i += 1
                while i < n and region[i] != q:
                    if region[i] == "\\":
                        i += 1
                    i += 1
            elif region.startswith("//", i):
                while i < n and region[i] != "\n":
                    i += 1
            elif c == "{":
                depth += 1
            elif c == "}":
                depth -= 1
            i += 1
        if depth != 0:
            log("NOT FOUND: конец readParams в TL_user")
            return
        close = i - 1
        region2 = region[:close] + inj + region[close:]
        write(p, s[:m.end()] + region2 + s[end:])
        log("OK: юзернейм в TL_user.readParams (для профиля)")
        return
    log("NOT FOUND: класс TL_user")


def patch_profile_balance():
    files = [p for p in java_files() if os.path.basename(p) == "ProfileActivity.java"]
    if not files:
        log("NOT FOUND: ProfileActivity.java")
        return
    pat = re.compile(r"balanceView\.setBalance\(\s*userInfo\.wallet_card\.balance\s*\)\s*;")
    for p in files:
        s = read(p)
        if "ModConfig.walletBalance(userInfo.wallet_card" in s:
            log("SKIP: плашка баланса уже пропатчена")
            return
        m = pat.search(s)
        if not m:
            log("NOT FOUND: balanceView.setBalance(userInfo.wallet_card.balance)")
            continue
        rep = ("balanceView.setBalance(userId == getUserConfig().getClientUserId() ? "
               "org.telegram.messenger.ModConfig.walletBalance(userInfo.wallet_card.balance) : userInfo.wallet_card.balance);")
        write(p, s[:m.start()] + rep + s[m.end():])
        log("OK: плашка «Баланс» в профиле")
        return


def info():
    for rel in ("TMessagesProj_App/build.gradle", "TMessagesProj_AppStandalone/build.gradle"):
        p = os.path.join(ROOT, rel)
        if os.path.exists(p):
            for line in read(p).splitlines():
                if "applicationId" in line:
                    log("INFO " + rel + ": " + line.strip())


def main():
    log("=== apply_mod ===")
    if not os.path.isdir(SRC):
        log("ERROR: не найдена папка исходников " + SRC)
        return
    if not add_modconfig():
        return
    patch_phone()
    patch_username()
    patch_verified()
    patch_balance()
    patch_profile_balance()
    patch_user_username()
    info()
    log("=== конец ===")
    write(os.path.join(ROOT, "mod_report.txt"), "\n".join(REPORT) + "\n")


if __name__ == "__main__":
    main()
