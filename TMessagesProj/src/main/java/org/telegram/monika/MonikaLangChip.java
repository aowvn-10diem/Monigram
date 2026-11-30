package org.telegram.monika;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.lang.ref.WeakReference;

import static org.telegram.messenger.AndroidUtilities.dp;

/** Nút nhỏ ở góc phải màn chào / đăng nhập để đổi nhanh giữa tiếng Việt và English (bấm lại để đổi về). */
public final class MonikaLangChip {
    private static WeakReference<View> current;

    private MonikaLangChip() {
    }

    /** @param rightDp lề phải (dp), @param topDp lề trên (dp, chưa tính thanh trạng thái), @param rebuild dựng lại màn hiện tại sau khi đổi. */
    public static void attach(FrameLayout parent, int rightDp, int topDp, Runnable rebuild) {
        final Context context = parent.getContext();
        final int accent = Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4);
        final TextView chip = new TextView(context);
        chip.setText(MonikaTabs.isVi() ? "EN" : "VI");
        chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        chip.setTypeface(AndroidUtilities.bold());
        chip.setTextColor(accent);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(dp(12), 0, dp(12), 0);
        final GradientDrawable bg = new GradientDrawable();
        bg.setColor(0);
        bg.setStroke(dp(1.5f), accent);
        bg.setCornerRadius(dp(14));
        chip.setBackground(bg);
        chip.setContentDescription("Language / Ngôn ngữ");
        chip.setOnClickListener(v -> toggle(rebuild));
        final int top = topDp + (AndroidUtilities.isTablet() ? 0 : (int) (AndroidUtilities.statusBarHeight / AndroidUtilities.density));
        parent.addView(chip, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, 28, Gravity.TOP | Gravity.RIGHT, 0, top, rightDp, 0));
        current = new WeakReference<>(chip);
    }

    public static void setVisible(boolean visible) {
        final View v = current == null ? null : current.get();
        if (v != null) {
            v.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
    }

    private static NotificationCenter.NotificationCenterDelegate pending;

    private static void toggle(Runnable rebuild) {
        final NotificationCenter nc = NotificationCenter.getGlobalInstance();
        if (pending != null) {
            nc.removeObserver(pending, NotificationCenter.reloadInterface); // lần đổi trước chưa xong (đang tải gói En): bỏ hẹn cũ
            pending = null;
        }
        final boolean vi = MonikaTabs.isVi();
        pending = new NotificationCenter.NotificationCenterDelegate() {
            @Override
            public void didReceivedNotification(int id, int account, Object... args) {
                nc.removeObserver(this, NotificationCenter.reloadInterface);
                if (pending == this) {
                    pending = null;
                }
                AndroidUtilities.runOnUIThread(rebuild, 100);
            }
        };
        nc.addObserver(pending, NotificationCenter.reloadInterface);
        MonikaLocale.setMode(vi ? MonikaLocale.EN : MonikaLocale.VI);
    }
}
