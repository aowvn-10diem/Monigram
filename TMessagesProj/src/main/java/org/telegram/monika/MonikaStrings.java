package org.telegram.monika;

import org.telegram.messenger.LocaleController;

import java.util.HashMap;

/** Chuỗi riêng của Monigram: tiếng Việt và tiếng Anh, chọn theo ngôn ngữ đang dùng trong app. */
public final class MonikaStrings {
    private static final HashMap<String, String[]> MAP = new HashMap<>();

    private static void put(String key, String vi, String en) {
        MAP.put(key, new String[]{vi, en});
    }

    static {
        put("title", "Monigram", "Monigram");
        put("settings_info", "Bong bóng chat, ngôn ngữ", "Chat bubbles, language");
        put("sec_bubble", "Bong bóng chat", "Chat bubbles");
        put("bubble_toggle", "Hiện tin nhắn mới dạng bong bóng", "Show new messages as bubbles");
        put("bubble_need_os", "Bong bóng chat cần Android 11 trở lên.", "Chat bubbles need Android 11 or newer.");
        put("bubble_system", "Cài đặt bong bóng của hệ thống", "System bubble settings");
        put("sys_on", "Đang bật", "On");
        put("sys_off", "Đang tắt", "Off");
        put("bubble_info",
                "Từ Android 11, hệ thống thường tắt bong bóng cho từng ứng dụng. Bật công tắc ở trên, rồi cho phép bong bóng trong cài đặt hệ thống thì tin nhắn mới mới nổi lên màn hình.",
                "Since Android 11 the system usually keeps bubbles off for each app. Turn the switch on, then allow bubbles in system settings so new messages can pop up.");
        put("bubble_dialog_title", "Hệ thống đang chặn bong bóng", "The system is blocking bubbles");
        put("bubble_dialog_msg",
                "Bong bóng chat đã bật trong Monigram nhưng Android đang tắt bong bóng cho ứng dụng. Mở cài đặt hệ thống để cho phép?",
                "Chat bubbles are on in Monigram but Android has bubbles off for the app. Open system settings to allow them?");
        put("btn_open", "Mở cài đặt", "Open settings");
        put("btn_later", "Để sau", "Later");
        put("sec_lang", "Ngôn ngữ", "Language");
        put("lang_row", "Ngôn ngữ ứng dụng", "App language");
        put("lang_auto", "Tự động (theo quốc gia)", "Automatic (by country)");
        put("lang_vi", "Tiếng Việt", "Tiếng Việt");
        put("lang_en", "English", "English");
        put("lang_info",
                "Mặc định là tiếng Việt. Khi máy đang ở nước khác, app tự chuyển sang tiếng Anh. Chọn Tiếng Việt hoặc English để cố định. Gói ngôn ngữ tải từ máy chủ nên lần đầu cần có mạng.",
                "Vietnamese is the default. When the phone is in another country the app switches to English. Pick Tiếng Việt or English to lock it. Language packs download from the server, so the first switch needs a connection.");
        put("ac_title", "Trung tâm hoạt động", "Activity center");
        put("ac_read_all", "Đọc hết", "Mark all read");
        put("ac_f_all", "Tất cả", "All");
        put("ac_f_mention", "Nhắc tên", "Mentions");
        put("ac_f_reply", "Trả lời", "Replies");
        put("ac_f_reaction", "Reaction", "Reactions");
        put("ac_f_unread", "Chưa đọc", "Unread");
        put("ac_today", "Hôm nay", "Today");
        put("ac_yesterday", "Hôm qua", "Yesterday");
        put("ac_older", "Cũ hơn", "Earlier");
        put("ac_empty", "Chưa có hoạt động nào. Khi ai đó nhắc tên, trả lời hoặc thả reaction vào tin của bạn, mọi thứ sẽ gom về đây.",
                "Nothing yet. When someone mentions you, replies or reacts to your message it will show up here.");
        put("ac_mention", "đã nhắc đến bạn", "mentioned you");
        put("ac_reply", "đã trả lời bạn", "replied to you");
        put("ac_reaction", "đã thả %s vào tin của bạn", "reacted %s to your message");
        put("ac_someone", "Ai đó", "Someone");
        put("ac_media", "[Tệp đính kèm]", "[Attachment]");
    }

    private MonikaStrings() {
    }

    public static String t(String key) {
        String[] v = MAP.get(key);
        if (v == null) {
            return key;
        }
        boolean vi = false;
        try {
            LocaleController.LocaleInfo info = LocaleController.getInstance().getCurrentLocaleInfo();
            vi = info != null && "vi".equals(info.shortName);
        } catch (Throwable ignore) {
        }
        return vi ? v[0] : v[1];
    }
}
