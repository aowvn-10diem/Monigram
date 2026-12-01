#!/usr/bin/env python3
"""Sinh theme Monigram (Ocean sáng + Ocean Night tối) thành 2 file .attheme trong assets.

Nguồn thiết kế: canvas thiết kế Monigram (token Ocean/Lagoon/Emerald/Ink/Slate/Mist).
Cách làm: lấy theme gốc của Telegram làm nền (bluebubbles.attheme cho sáng, darkblue.attheme cho tối),
chồng các khóa Monigram lên. Khóa chat_out* lấy từ darkblue (chữ trắng trên bong bóng đậm) rồi đổi màu nền.

Chạy:  python3 scripts/gen-monika-themes.py          (ghi đè 2 file monika_*.attheme)
        python3 scripts/gen-monika-themes.py --check  (chỉ kiểm tên khóa, không ghi)
Khi sửa token, sửa ở TOKENS bên dưới rồi chạy lại và commit 2 file sinh ra.
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "TMessagesProj/src/main/assets"
THEME_COLORS = ROOT / "TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ThemeColors.java"

TOKENS = {
    "day": dict(
        bg=0xF2F4F7, surface=0xFFFFFF, surface2=0xF2F4F7, line=0xE6E8EC, lineSoft=0xF0F1F4,
        text=0x0E1420, text2=0x5B6472, text3=0x6B7380, hint=0x8A93A0,
        accent=0x0758C8, accentPressed=0x05449C, accentText=0x0758C8, accentTint=0xE3EDFB,
        lagoon=0x079CB3, lagoonText=0x066B7B, online=0x12BA7A,
        inBubble=0xFFFFFF, inBubbleSel=0xE3EDFB, outBubble=0x0758C8, outBubbleSel=0x05449C,
        outMeta=0xD6E4FA, outLink=0xFFFFFF, muted=0x6B7380, chip=0xE3E7EC,
        selector=0x140E1420, base="bluebubbles.attheme",
    ),
    "night": dict(
        bg=0x0B0F17, surface=0x151B26, surface2=0x1E2633, line=0x263041, lineSoft=0x1E2633,
        text=0xEEF2F7, text2=0xA3ADBB, text3=0x8E98A7, hint=0x8E98A7,
        accent=0x1F66D9, accentPressed=0x1A57BB, accentText=0x6AA2FF, accentTint=0x16284A,
        lagoon=0x22B8CF, lagoonText=0x5CCFDF, online=0x5FE0AE,
        inBubble=0x1A212D, inBubbleSel=0x16284A, outBubble=0x1F66D9, outBubbleSel=0x1A57BB,
        outMeta=0xCFE0FF, outLink=0xFFFFFF, muted=0x3A4659, chip=0x1E2633,
        selector=0x14FFFFFF, base="darkblue.attheme",
    ),
}


def overrides(t):
    A = lambda c, a=0xFF: (a << 24) | c  # noqa: E731
    o = {}

    def put(c, *keys, alpha=0xFF):
        for k in keys:
            o[k] = A(c, alpha)

    # --- nền, chữ, đường kẻ
    put(t["surface"], "windowBackgroundWhite", "dialogBackground", "chat_emojiPanelBackground")
    put(t["bg"], "windowBackgroundGray", "dialogBackgroundGray")
    put(t["text"], "windowBackgroundWhiteBlackText", "dialogTextBlack")
    put(t["text2"], "windowBackgroundWhiteGrayText", "windowBackgroundWhiteGrayText2", "dialogTextGray",
        "dialogTextGray2", "windowBackgroundWhiteGrayIcon")
    put(t["text3"], "windowBackgroundWhiteGrayText3", "windowBackgroundWhiteGrayText4", "dialogTextGray3",
        "dialogTextGray4")
    put(t["line"], "divider")
    # --- điểm nhấn Ocean
    put(t["accentText"], "windowBackgroundWhiteBlueText", "windowBackgroundWhiteBlueText2",
        "windowBackgroundWhiteBlueText3", "windowBackgroundWhiteBlueText4", "windowBackgroundWhiteBlueText5",
        "windowBackgroundWhiteBlueText6", "windowBackgroundWhiteBlueText7", "windowBackgroundWhiteBlueHeader",
        "windowBackgroundWhiteBlueIcon", "windowBackgroundWhiteLinkText", "dialogTextBlue", "dialogTextBlue2",
        "dialogTextBlue4", "dialogButton", "windowBackgroundWhiteInputFieldActivated")
    put(t["accent"], "switchTrackBlueChecked", "switchTrackChecked", "checkboxSquareBackground",
        "radioBackgroundChecked", "checkbox", "dialogRoundCheckBox", "progressCircle", "fastScrollActive",
        "chat_messagePanelSend", "chat_goDownButtonCounterBackground", "chat_inLoader", "chat_inFileProgress")
    put(0xFFFFFF, "dialogRoundCheckBoxCheck", "checkboxSquareCheck", "checkboxCheck")
    # --- thanh trên (phẳng, cùng màu danh sách)
    put(t["surface"], "actionBarDefault", "actionBarDefaultSubmenuBackground", "actionBarActionModeDefault",
        "actionBarActionModeDefaultTop")
    put(t["text"], "actionBarDefaultTitle", "actionBarDefaultIcon", "actionBarDefaultSearch",
        "actionBarDefaultSubmenuItem", "actionBarActionModeDefaultIcon")
    put(t["text2"], "actionBarDefaultSubtitle", "actionBarDefaultSubmenuItemIcon")
    put(t["hint"], "actionBarDefaultSearchPlaceholder")
    put(t["lineSoft"], "actionBarDefaultSubmenuSeparator")
    o["actionBarDefaultSelector"] = t["selector"]
    o["actionBarActionModeDefaultSelector"] = t["selector"]
    # --- danh sách chat
    put(t["online"], "chats_onlineCircle")
    put(t["accent"], "chats_unreadCounter", "chats_actionBackground", "chats_verifiedBackground",
        "chats_tabUnreadActiveBackground", "chats_menuTopBackground", "chats_menuTopBackgroundCats")
    put(t["accentPressed"], "chats_actionPressedBackground")
    put(t["muted"], "chats_unreadCounterMuted", "chats_tabUnreadUnactiveBackground")
    put(0xFFFFFF, "chats_unreadCounterText", "chats_actionIcon", "chats_verifiedCheck")
    put(t["text"], "chats_name", "chats_nameMessage", "chats_nameMessage_threeLines", "chats_menuItemText")
    put(t["text2"], "chats_message", "chats_message_threeLines", "chats_attachMessage", "chats_actionMessage",
        "chats_menuItemIcon")
    put(t["text3"], "chats_date", "chats_date_bold")
    put(t["hint"], "chats_pinnedIcon", "chats_muteIcon")
    put(t["lagoon"], "chats_sentCheck", "chats_sentReadCheck")
    put(t["surface"], "chats_menuBackground")
    # --- trong cuộc chat: nền phẳng, bong bóng nhận trắng, bong bóng gửi Ocean
    put(t["bg"], "chat_wallpaper")
    put(t["inBubble"], "chat_inBubble")
    put(t["inBubbleSel"], "chat_inBubbleSelected")
    put(t["outBubble"], "chat_outBubble")
    put(t["outBubbleSel"], "chat_outBubbleSelected")
    put(t["text"], "chat_messageTextIn")
    put(0xFFFFFF, "chat_messageTextOut", "chat_outReplyNameText", "chat_outForwardedNameText",
        "chat_outSiteNameText", "chat_outReplyMessageText", "chat_outSentCheckRead", "chat_outSentCheckReadSelected",
        "chat_outFileNameText", "chat_outAudioTitleText")
    put(t["accentText"], "chat_messageLinkIn")
    put(t["outLink"], "chat_messageLinkOut")
    put(t["text3"], "chat_inTimeText", "chat_inViews", "chat_inSentClock", "chat_inTimeSelectedText",
        "chat_inViewsSelected", "chat_inSentClockSelected")
    put(t["outMeta"], "chat_outTimeText", "chat_outTimeSelectedText", "chat_outViews", "chat_outViewsSelected",
        "chat_outSentCheck", "chat_outSentCheckSelected", "chat_outSentClock", "chat_outSentClockSelected",
        "chat_outFileInfoText", "chat_outFileInfoSelectedText", "chat_outAudioPerfomerText",
        "chat_outAudioDurationText", "chat_outReplyMediaMessageText", "chat_outReplyLine", "chat_outReplyLine2",
        "chat_outPreviewLine")
    put(t["lagoon"], "chat_inReplyLine", "chat_inPreviewLine")
    put(t["lagoonText"], "chat_inReplyNameText", "chat_inForwardedNameText", "chat_inSiteNameText")
    put(t["text"], "chat_inReplyMessageText", "chat_inFileNameText", "chat_inAudioTitleText")
    put(t["text2"], "chat_inReplyMediaMessageText", "chat_inFileInfoText", "chat_inAudioPerfomerText",
        "chat_inAudioDurationText")
    put(t["surface"], "chat_messagePanelBackground", "chat_topPanelBackground")
    put(t["text"], "chat_messagePanelText", "chat_topPanelTitle")
    put(t["hint"], "chat_messagePanelHint")
    put(t["accent"], "chat_messagePanelCursor", "chat_topPanelLine", "chat_replyPanelLine", "chat_replyPanelName",
        "chat_messagePanelVoiceBackground")
    put(t["text2"], "chat_messagePanelIcons", "chat_topPanelMessage", "chat_replyPanelIcons", "chat_replyPanelClose",
        "chat_topPanelClose", "chat_emojiPanelIcon")
    put(t["accentText"], "chat_emojiPanelIconSelected", "chat_emojiPanelStickerPackSelectorLine")
    put(t["chip"], "chat_serviceBackground", "chat_serviceBackgroundSelected")
    put(t["text2"], "chat_serviceText")
    put(t["accentText"], "chat_fieldOverlayText")
    put(t["surface"], "chat_goDownButton")
    put(t["accentText"], "chat_unreadMessagesStartText")
    put(t["accentText"], "chat_unreadMessagesStartArrowIcon")
    put(t["surface2"], "chat_unreadMessagesStartBackground")
    return o


def known_keys():
    src = THEME_COLORS.read_text(encoding="utf-8")
    return set(re.findall(r'colorKeysMap\.put\(key_[A-Za-z0-9_]+, "([A-Za-z0-9_]+)"\)', src))


def load_theme(path):
    """Trả về dict key -> dòng 'k=v' gốc, bỏ phần ảnh nền (WPS...) và khóa nền gradient."""
    d = {}
    for line in path.read_text(encoding="latin-1").splitlines():
        if line.startswith("WPS") or line.startswith("WLS"):
            break
        if "=" not in line:
            continue
        k, v = line.split("=", 1)
        d[k.strip()] = v.strip()
    return d


def to_signed(v):
    v &= 0xFFFFFFFF
    return v - (1 << 32) if v >= (1 << 31) else v


def build(name, check_only=False):
    t = TOKENS[name]
    keys = known_keys()
    base = load_theme(ASSETS / t["base"])
    if name == "day":  # chữ trắng trên bong bóng đậm: mượn khóa chat_out* của theme tối
        dark = load_theme(ASSETS / TOKENS["night"]["base"])
        for k, v in dark.items():
            if k.startswith("chat_out") and k not in base:
                base[k] = v
        # bluebubbles có sẵn vài khóa out* kiểu bong bóng sáng: ép về bản của darkblue
        for k, v in dark.items():
            if k.startswith("chat_out") and k.endswith(("Seekbar", "SeekbarSelected", "SeekbarFill", "Progress",
                                                         "AudioSelectedProgress", "Loader", "LoaderSelected",
                                                         "FileBackground", "FileBackgroundSelected",
                                                         "FileProgress", "FileProgressSelected", "AudioCacheSeekbar")):
                base[k] = v
    ov = overrides(t)
    bad = sorted(k for k in ov if k not in keys)
    if bad:
        raise SystemExit("Khóa không tồn tại trong ThemeColors: " + ", ".join(bad))
    for k in ("chat_wallpaper_gradient_to", "chat_wallpaper_gradient_rotation", "chat_outBubbleGradient",
              "chat_outBubbleGradient2", "chat_outBubbleGradient3", "chat_outBubbleGradientAnimated",
              "chat_outBubbleGradientSelectedOverlay"):
        base.pop(k, None)
    for k, v in ov.items():
        base[k] = str(to_signed(v))
    if not check_only:
        out = ASSETS / ("monika_%s.attheme" % name)
        out.write_text("".join("%s=%s\n" % kv for kv in sorted(base.items())), encoding="utf-8")
        print("ghi", out.relative_to(ROOT), len(base), "khóa")
    else:
        print(name, "ok", len(ov), "khóa override")


if __name__ == "__main__":
    for n in TOKENS:
        build(n, "--check" in sys.argv)
