package org.telegram.monika;

import android.os.Bundle;
import android.view.View;

import org.telegram.messenger.LocaleController;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.glass.GlassTabView;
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

    private static Runnable menuTabOpener;
    private static View.OnLongClickListener menuLongClick;
    private static MonikaDb.Listener bellListener;

    /** MainTabsActivity đăng ký cách mở trang Menu (hồ sơ) và bộ chọn tài khoản, để ảnh đại diện góc phải dùng. */
    public static void bindMenuTab(Runnable opener, View.OnLongClickListener longClick) {
        menuTabOpener = opener;
        menuLongClick = longClick;
    }

    public static void openMenuTab() {
        if (menuTabOpener != null) {
            menuTabOpener.run();
        }
    }

    public static boolean menuLongClick(View anchor) {
        return menuLongClick != null && menuLongClick.onLongClick(anchor);
    }

    /** Nút chuông ở thanh dưới: mở Trung tâm hoạt động. */
    public static void openBell(BaseFragment host) {
        try {
            host.presentFragment(new ActivityCenterFragment());
        } catch (Throwable e) {
            org.telegram.messenger.FileLog.e(e);
        }
    }

    /** Gắn số chưa đọc của Trung tâm hoạt động lên chuông ở thanh dưới. */
    public static void bindBellBadge(GlassTabView tab, int account) {
        unbindBell();
        bellListener = () -> MonikaDb.unreadCount(account, count ->
            tab.setCounter(count == null || count <= 0 ? null : (count > 99 ? "99+" : String.valueOf(count)), false, true));
        MonikaDb.addListener(bellListener);
        bellListener.onChanged();
    }

    private static void unbindBell() {
        if (bellListener != null) {
            MonikaDb.removeListener(bellListener);
            bellListener = null;
        }
    }

    public static void unbindAll() {
        unbindBell();
        menuTabOpener = null;
        menuLongClick = null;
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
            case "bell":
                return vi ? "Thông báo" : "Alerts";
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
        dialogs.search("", true);
    }
}
