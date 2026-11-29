package org.telegram.monika;

import android.os.Bundle;

import org.telegram.messenger.LocaleController;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ContactsActivity;
import org.telegram.ui.DialogsActivity;

/** Nhãn và hành động của thanh dưới đáy Monigram: Chat, Hoạt động, Soạn, Tìm, Menu. */
public final class MonikaTabs {

    private MonikaTabs() {
    }

    private static Runnable activityTabOpener;

    /** MainTabsActivity đăng ký cách chuyển sang tab Hoạt động. */
    public static void bindActivityTab(Runnable opener) {
        activityTabOpener = opener;
    }

    public static void openActivityTab() {
        if (activityTabOpener != null) {
            activityTabOpener.run();
        }
    }

    static boolean isVi() {
        try {
            LocaleController.LocaleInfo info = LocaleController.getInstance().getCurrentLocaleInfo();
            return info != null && "vi".equals(info.shortName);
        } catch (Throwable ignore) {
            return false;
        }
    }

    public static String label(String key) {
        final boolean vi = isVi();
        switch (key) {
            case "compose":
                return vi ? "Soạn" : "Compose";
            case "search":
                return vi ? "Tìm" : "Search";
            case "menu":
                return "Menu";
            default:
                return key;
        }
    }

    /** Nút Soạn: mở danh sách liên hệ để chọn người nhận tin mới (giống nút soạn tin của Telegram). */
    public static void openCompose(BaseFragment host) {
        final Bundle args = new Bundle();
        args.putBoolean("destroyAfterSelect", true);
        host.presentFragment(new ContactsActivity(args));
    }

    /** Nút Tìm: mở ô tìm kiếm của danh sách chat. */
    public static void openSearch(DialogsActivity dialogs) {
        if (dialogs == null) {
            return;
        }
        final ActionBar bar = dialogs.getActionBar();
        if (bar != null) {
            bar.openSearchField(true);
        }
    }
}
