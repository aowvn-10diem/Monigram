#!/usr/bin/env python3
"""Lấy gói tiếng Việt của Telegram Android từ translations.telegram.org (trang công khai) và sinh
TMessagesProj/src/main/assets/monika_vi.xml để nhúng sẵn vào APK (không phải chờ tải từ máy chủ).

Chỉ lấy bản dịch đã được duyệt (dòng .tr-value đầu tiên). Khóa chưa có bản dịch thì bỏ qua, app tự dùng tiếng Anh.
Đổi chữ "Telegram" -> "Monigram" ở các khóa thuộc BRAND_KEYS / BRAND_PREFIXES (xem bên dưới).

Chạy:  python3 scripts/fetch-vi-langpack.py            (tải, dùng cache ở .cache/vi nếu có)
       python3 scripts/fetch-vi-langpack.py --offline  (chỉ dùng cache)
"""
import html
import json
import os
import re
import sys
import urllib.parse
import urllib.request
from concurrent.futures import ThreadPoolExecutor

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CACHE = os.path.join(ROOT, ".cache", "vi")
OUT = os.path.join(ROOT, "TMessagesProj/src/main/assets/monika_vi.xml")
BASE = "https://translations.telegram.org/vi/android/"
SECTIONS = ["login", "chat_list", "private_chats", "groups_and_channels", "profile", "settings", "stories",
            "wallet", "camera_and_media", "bots_and_payments", "passport", "general", "unsorted"]

# Khóa mà chữ "Telegram" nói về CHÍNH app (đổi thành Monigram). Các khóa khác giữ nguyên
# vì nghĩa là dịch vụ Telegram thật (Premium, Passport, Support, mã gửi qua app Telegram khác...).
BRAND_KEYS = set(
    ["Page%dTitle" % i for i in range(1, 7)] + ["Page%dMessage" % i for i in range(1, 7)] + [
        "NoChats", "NoChatsContactsHelp", "QRCodePermissionNoCameraWithHint",
        "AppName", "AppNameBeta", "AllowReadCallAndSms", "AllowFillNumber", "AllowReadCallLog", "AllowReadCallAndLog",
        "AllowReadSms", "AllowReadCall", "EnterYourTelegramPasscode", "UpdateTelegram",
    ])
BRAND_PREFIXES = ("Permissions", "PermissionNo", "PermissionContacts")

UA = {"User-Agent": "Mozilla/5.0 (Monigram langpack build)"}


def fetch(url, data=None):
    headers = dict(UA)
    if data is not None:
        headers["X-Requested-With"] = "XMLHttpRequest"  # POST "load more" trả JSON
    req = urllib.request.Request(url, data=data, headers=headers)
    with urllib.request.urlopen(req, timeout=120) as r:
        return r.read().decode("utf-8")


ROW = re.compile(r'<div class="tr-key-row"[^>]*data-key="([^"]+)"(.*?)(?=<div class="tr-key-row-wrap">|<div class="tr-load-more|</section>|\Z)', re.S)
APPROVED = re.compile(r'<div class="tr-value">.*?<span class="value">(.*?)</span></span></a></div>', re.S)


def clean(v):
    v = re.sub(r"<br\s*/?>", "\n", v)
    v = re.sub(r"<[^>]+>", "", v)
    v = html.unescape(v)
    return v.strip("​")


def parse(page):
    out = {}
    for key, body in ROW.findall(page):
        m = APPROVED.search(body)
        if m:
            out[html.unescape(key)] = clean(m.group(1))
    return out


def section(name, offline):
    path = os.path.join(CACHE, name + ".json")
    if os.path.exists(path):
        return json.load(open(path, encoding="utf-8"))
    if offline:
        raise SystemExit("thiếu cache " + name)
    url = BASE + name + "/"
    page = fetch(url)
    res = parse(page)
    m = re.search(r'data-offset="(\d+)"(?: data-offset-data="([^"]*)")?', page)
    while m:
        body = {"offset": m.group(1), "more": "1"}
        if m.group(2):
            body["offset_data"] = html.unescape(m.group(2))
        more = json.loads(fetch(url, urllib.parse.urlencode(body).encode()))
        mh = more.get("more_html") or ""
        if not mh:
            break
        res.update(parse(mh))
        m = re.search(r'data-offset="(\d+)"(?: data-offset-data="([^"]*)")?', mh)
    os.makedirs(CACHE, exist_ok=True)
    json.dump(res, open(path, "w", encoding="utf-8"), ensure_ascii=False)
    return res


# Đổi mọi chữ "Telegram" hiển thị thành "Monigram" (sếp yêu cầu 01/12/2026), TRỪ phần nằm trong URL / tên miền / @tên.
URL_PROTECT = re.compile(r"(?:Telegram API|https?://[^\s\"'<>)\]]+|[\w.-]*telegram\.(?:org|me|dog)[^\s\"'<>)\]]*|\bt\.me/[^\s\"'<>)\]]*|@\w*[Tt]elegram\w*)")


PLAN_NAME = {"vi": "Công việc+", "en": "Work+"}  # tên gói trả phí (thay "Premium"), sếp chốt 01/12/2026


def rebrand(v, lang="en"):
    saved = []

    def keep(m):
        saved.append(m.group(0))
        return "\u0001%d\u0002" % (len(saved) - 1)

    v = URL_PROTECT.sub(keep, v)
    v = v.replace("Telegram", "Monigram").replace("TELEGRAM", "MONIGRAM")
    v = v.replace("Monigram Premium", PLAN_NAME[lang]).replace("Premium", PLAN_NAME[lang])
    return re.sub("\u0001(\\d+)\u0002", lambda m: saved[int(m.group(1))], v)


VI_OVERRIDES = {
    # dòng Giới thiệu dưới số phiên bản (sếp chốt 01/12/2026), giữ ghi công Telegram API
    "TelegramVersion": "Monigram cho Android %1$s\nỨng dụng không chính thức, phát triển bởi AowVN, sử dụng Telegram API",
}


def brand(key, v):
    return VI_OVERRIDES.get(key) or rebrand(v, "vi")


def esc(v):
    # đúng quy ước file ngôn ngữ của Telegram: \n, \' và XML-escape
    v = v.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    v = v.replace("\\", "\\\\").replace("\n", "\\n").replace("'", "\\'").replace('"', '\\"')
    return v


def load_en():
    import xml.etree.ElementTree as ET
    path = os.path.join(ROOT, "TMessagesProj/src/main/res/values/strings.xml")
    return {e.get("name"): (e.text or "") for e in ET.parse(path).getroot().iter("string")}


PH = re.compile(r"%(?:\d+\$)?[-#+ 0,(]*\d*(?:\.\d+)?[sdf]")


def phs(v):
    return sorted(m[-1] for m in PH.findall(v.replace("%%", "")))


STRAY = re.compile(r"%(?!(?:\d+\$)?[-#+ 0,(]*\d*(?:\.\d+)?[sdf]|%)")


def fit(allv, en):
    """Chỉ giữ khóa app có thật. Khóa số nhiều trên site là tên gốc, trong app là <tên>_other (tiếng Việt chỉ có dạng other).
    Bỏ bản dịch lệch placeholder (%s/%d) để không làm app văng khi format."""
    out = {}
    dropped = []
    for k, v in allv.items():
        plain = en.get(k)
        plural = en.get(k + "_other")
        if plain is not None and plural is not None:
            plain_ok = phs(plain) == phs(v)
            target, ref = (k, plain) if plain_ok else (k + "_other", plural)
        elif plain is not None:
            target, ref = k, plain
        elif plural is not None:
            target, ref = k + "_other", plural
        else:
            continue
        if phs(ref) != phs(v) or STRAY.search(v.replace("%%", "")):
            dropped.append(k)
            continue
        out[target] = v
    return out, dropped


def patch_en():
    """Đổi chữ Telegram -> Monigram trong chuỗi tiếng Anh gốc (res/values/strings.xml) cho cùng các khóa thương hiệu,
    mỗi dòng sửa gắn cờ <!-- [MONIKA] --> để scripts/check-hooks.sh đếm."""
    path = os.path.join(ROOT, "TMessagesProj/src/main/res/values/strings.xml")
    out, n = [], 0
    for line in open(path, encoding="utf-8").read().split("\n"):
        m = re.match(r'(\s*<string name="([^"]+)"[^>]*>)(.*)(</string>)(.*)$', line)
        if m and rebrand(m.group(3)) != m.group(3):
            line = m.group(1) + rebrand(m.group(3)) + m.group(4) + m.group(5)
            if "MONIKA" not in line:
                line += " <!-- [MONIKA] -->"
            n += 1
        out.append(line)
    open(path, "w", encoding="utf-8").write("\n".join(out))
    print("đã đổi %d chuỗi tiếng Anh sang Monigram" % n)


def main():
    offline = "--offline" in sys.argv
    if "--patch-en" in sys.argv:
        patch_en()
        return
    with ThreadPoolExecutor(4) as ex:
        parts = list(ex.map(lambda s: section(s, offline), SECTIONS))
    allv = {}
    for p in parts:
        allv.update(p)
    allv, dropped = fit(allv, load_en())
    print("bỏ %d khóa lệch placeholder: %s" % (len(dropped), ", ".join(sorted(dropped)[:12])))
    lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
    for k in sorted(allv):
        v = brand(k.replace("_other", ""), allv[k])
        if v:
            lines.append('    <string name="%s">%s</string>' % (k, esc(v)))
    lines.append("</resources>")
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    open(OUT, "w", encoding="utf-8").write("\n".join(lines) + "\n")
    print("đã ghi %d chuỗi -> %s" % (len(allv), OUT))


if __name__ == "__main__":
    main()
