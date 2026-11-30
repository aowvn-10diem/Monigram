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

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * Ngôn ngữ mặc định của Monigram: tiếng Việt; máy đang ở nước khác thì tiếng Anh.
 * Chế độ: AUTO (mỗi lần mở app đánh giá lại theo quốc gia), VI/EN (cố định do người dùng chọn),
 * OTHER (người dùng đã chọn ngôn ngữ khác trong màn Ngôn ngữ gốc của Telegram, ta không đụng vào).
 */
public final class MonikaLocale {
    public static final int AUTO = 0, VI = 1, EN = 2, OTHER = 3;
    private static final String K_MODE = "monika_lang_mode";
    private static final String K_AUTO = "monika_lang_auto";
    private static final String K_STAMP = "monika_vi_stamp";

    private MonikaLocale() {
    }

    /** Gọi trong constructor LocaleController (không được dùng getInstance ở đây). Trả null = giữ lựa chọn gốc. */
    public static LocaleController.LocaleInfo chooseInitial(LocaleController lc) {
        try {
            SharedPreferences p = MessagesController.getGlobalMainSettings();
            int mode = p.getInt(K_MODE, AUTO);
            if (mode == OTHER) {
                return null;
            }
            if (mode == VI || mode == EN) {
                final String chosen = p.getString("language", null);
                if (chosen != null && !chosen.equals(p.getString(K_AUTO, null))) {
                    // người dùng đã chọn ngôn ngữ khác trong màn Ngôn ngữ gốc: không ép lại
                    p.edit().putInt(K_MODE, OTHER).apply();
                    return null;
                }
                return infoFor(lc, mode == VI ? "vi" : "en");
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
        if ("vi".equals(code)) {
            final LocaleController.LocaleInfo vi = bundledVietnamese();
            if (vi != null) {
                return vi;
            }
        }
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

    /**
     * Gói tiếng Việt nhúng sẵn trong APK (assets/monika_vi.xml, sinh bởi scripts/fetch-vi-langpack.py), chép ra thư mục
     * app ở lần chạy đầu và mỗi lần cài bản mới. Là ngôn ngữ "local" nên không bị tải đè từ máy chủ, không cần mạng.
     */
    private static LocaleController.LocaleInfo bundledVietnamese() {
        try {
            final Context ctx = ApplicationLoader.applicationContext;
            final File target = new File(ApplicationLoader.getFilesDirFixed(), "monika_vi.xml");
            final long stamp = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0).lastUpdateTime;
            final SharedPreferences p = MessagesController.getGlobalMainSettings();
            if (!target.exists() || p.getLong(K_STAMP, 0) != stamp) {
                try (InputStream in = ctx.getAssets().open("monika_vi.xml"); FileOutputStream out = new FileOutputStream(target)) {
                    final byte[] buf = new byte[32 * 1024];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                    }
                }
                p.edit().putLong(K_STAMP, stamp).apply();
            }
            final LocaleController.LocaleInfo info = new LocaleController.LocaleInfo();
            info.name = "Tiếng Việt";
            info.nameEnglish = "Vietnamese";
            info.shortName = "vi";
            info.baseLangCode = "";
            info.pluralLangCode = "vi";
            info.pathToFile = target.getAbsolutePath();
            return info;
        } catch (Throwable e) {
            FileLog.e(e);
            return null;
        }
    }
}
