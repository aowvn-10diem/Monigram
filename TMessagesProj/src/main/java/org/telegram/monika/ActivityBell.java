package org.telegram.monika;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

/** Icon chuông + badge số chưa đọc trên thanh trên của danh sách chat. */
final class ActivityBell {
    private static final int ITEM_ID = 9001;

    private ActivityBell() {
    }

    static void attach(BaseFragment fragment, ActionBarMenu menu, int account) {
        Context context = fragment.getParentActivity();
        if (context == null) {
            context = menu.getContext();
        }
        ActionBarMenuItem bell = menu.addItem(ITEM_ID, R.drawable.msg_notifications);
        bell.setContentDescription(MonikaStrings.t("ac_title"));
        bell.setOnClickListener(v -> fragment.presentFragment(new ActivityCenterFragment()));
        Badge badge = new Badge(context, account);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(AndroidUtilities.dp(18), AndroidUtilities.dp(18), Gravity.TOP | Gravity.RIGHT);
        lp.topMargin = AndroidUtilities.dp(6);
        lp.rightMargin = AndroidUtilities.dp(3);
        bell.addView(badge, lp);
    }

    /** TextView tròn hiện số chưa đọc; tự đăng ký/hủy theo vòng đời view. */
    private static final class Badge extends TextView implements MonikaDb.Listener {
        private final int account;

        Badge(Context context, int account) {
            super(context);
            this.account = account;
            setGravity(Gravity.CENTER);
            setTextSize(10);
            setTypeface(Typeface.DEFAULT_BOLD);
            setTextColor(Color.WHITE);
            setBackground(Theme.createRoundRectDrawable(AndroidUtilities.dp(9), 0xFFE5453D));
            setVisibility(View.GONE);
            setClickable(false);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            MonikaDb.addListener(this);
            onChanged();
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            MonikaDb.removeListener(this);
        }

        @Override
        public void onChanged() {
            MonikaDb.unreadCount(account, count -> {
                if (count <= 0) {
                    setVisibility(View.GONE);
                } else {
                    setText(count > 99 ? "99+" : String.valueOf(count));
                    setVisibility(View.VISIBLE);
                }
            });
        }
    }
}
