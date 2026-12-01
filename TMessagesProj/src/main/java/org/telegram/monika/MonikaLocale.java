package org.telegram.monika;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.telephony.TelephonyManager;
import android.text.TextUtils;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserConfig;

import java.util.Locale;

/**
 * Ngôn ngữ mặc định của Monigram: tiếng Việt; máy đang ở nước khác thì tiếng Anh.
 * Chế độ: AUTO (mỗi lần mở app đánh giá lại theo quốc gia), VI/EN (cố định do người dùng chọn),
 * OTHER (người dùng đã chọn ngôn ngữ khác trong màn Ngôn ngữ gốc của Telegram, ta không đụng vào).
 */
public final class MonikaLocale {
    public static final int AUTO = 0, VI = 1, EN = 2, OTHER = 3;
    private static final String K_MODE = "monika_lang_mode";
    private static final String K_AUTO = "monika_lang_auto";

    private MonikaLocale() {
    }

    /** Gọi trong constructor LocaleController (không được dùng getInstance ở đây). Trả null = giữ lựa chọn gốc. */
    public static LocaleController.LocaleInfo chooseInitial(LocaleController lc) {
        try {
            SharedPreferences p = MessagesController.getGlobalMainSettings();
            if (p.getInt(K_MODE, AUTO) != AUTO) {
                return null;
            }
            String saved = p.getString("language", null);
            String auto = p.getString(K_AUTO, null);
            if (saved != null && !saved.equals(auto)) {
                p.edit().putInt(K_MODE, OTHER).apply();
                return null;
            }
            LocaleController.LocaleInfo info = infoFor(lc, detectCode());
            p.edit().putString(K_AUTO, info.getKey()).apply();
            return info;
        } catch (Throwable e) {
            FileLog.e(e);
            return null;
        }
    }

    public static int getMode() {
        return MessagesController.getGlobalMainSettings().getInt(K_MODE, AUTO);
    }

    public static void setMode(int mode) {
        LocaleController lc = LocaleController.getInstance();
        SharedPreferences p = MessagesController.getGlobalMainSettings();
        String code = mode == VI ? "vi" : mode == EN ? "en" : detectCode();
        LocaleController.LocaleInfo info = infoFor(lc, code);
        p.edit().putInt(K_MODE, mode).putString(K_AUTO, info.getKey()).apply();
        lc.applyLanguage(info, true, false, UserConfig.selectedAccount);
    }

    /** "vi" nếu ở Việt Nam hoặc không xác định được, ngược lại "en". */
    static String detectCode() {
        String country = "";
        try {
            TelephonyManager tm = (TelephonyManager) ApplicationLoader.applicationContext.getSystemService(Context.TELEPHONY_SERVICE);
            if (tm != null) {
                country = tm.getNetworkCountryIso();
                if (TextUtils.isEmpty(country)) {
                    country = tm.getSimCountryIso();
                }
            }
        } catch (Throwable ignore) {
        }
        if (TextUtils.isEmpty(country)) {
            try {
                country = Resources.getSystem().getConfiguration().locale.getCountry();
            } catch (Throwable ignore) {
            }
        }
        if (TextUtils.isEmpty(country) || "vn".equalsIgnoreCase(country)) {
            return "vi";
        }
        return "en";
    }

    private static LocaleController.LocaleInfo infoFor(LocaleController lc, String code) {
        LocaleController.LocaleInfo info = lc.getLanguageFromDict(code);
        if (info != null) {
            return info;
        }
        info = new LocaleController.LocaleInfo();
        if ("vi".equals(code)) {
            info.name = "Tiếng Việt";
            info.nameEnglish = "Vietnamese";
        } else {
            info.name = "English";
            info.nameEnglish = "English";
        }
        info.shortName = code;
        info.baseLangCode = "";
        info.pluralLangCode = code;
        info.pathToFile = "remote";
        return info;
    }
}
