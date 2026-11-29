package org.telegram.monika;

import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

import org.telegram.messenger.MessagesController;
import org.telegram.messenger.SharedConfig;

/** Cài đặt riêng của Monigram (lưu cùng "mainconfig"). */
public final class MonikaSettings {
    public static final String K_BUBBLES = "monika_chatBubbles";

    private MonikaSettings() {
    }

    public static boolean bubblesSupported() {
        return Build.VERSION.SDK_INT >= 30;
    }

    /** Mặc định TẮT; SharedConfig.chatBubbles đọc lại từ đây khi khởi động (hook trong SharedConfig.loadConfig). */
    public static void setChatBubbles(boolean on) {
        MessagesController.getGlobalMainSettings().edit().putBoolean(K_BUBBLES, on).apply();
        SharedConfig.chatBubbles = on && bubblesSupported();
    }

    /** Hệ thống có đang cho app hiện bong bóng không. */
    public static boolean systemAllowsBubbles(Context context) {
        if (Build.VERSION.SDK_INT < 29) {
            return false;
        }
        try {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            return nm != null && nm.areBubblesAllowed();
        } catch (Throwable e) {
            return false;
        }
    }
}
