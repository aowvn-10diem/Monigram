package org.telegram.monika;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AnimatedLinearLayout;
import org.telegram.ui.Components.LayoutHelper;

import static org.telegram.messenger.AndroidUtilities.dp;

/** Thẻ "Cần bạn" trên đầu danh sách chat: số việc cần trả lời, vòng tiến độ, nút Xem. */
public class MonikaNeedCard extends FrameLayout implements NotificationCenter.NotificationCenterDelegate {

    private final int account;
    private final AnimatedLinearLayout host;
    private final Ring ring;
    private final TextView title;
    private final TextView sub;
    private final Runnable refresh = this::refresh;

    public static void attach(AnimatedLinearLayout panel, int account) {
        final MonikaNeedCard card = new MonikaNeedCard(panel.getContext(), panel, account);
        panel.addView(card, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        card.refresh();
    }

    private MonikaNeedCard(Context context, AnimatedLinearLayout host, int account) {
        super(context);
        this.host = host;
        this.account = account;

        final int accent = Theme.getColor(Theme.key_chats_unreadCounter);
        setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        setPadding(dp(16), dp(10), dp(16), dp(10));

        ring = new Ring(context, accent);
        addView(ring, LayoutHelper.createFrame(44, 44, Gravity.START | Gravity.CENTER_VERTICAL));

        final LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);
        title = text(context, 15.5f, Theme.getColor(Theme.key_windowBackgroundWhiteBlackText), true);
        sub = text(context, 13, Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), false);
        texts.addView(title);
        texts.addView(sub);
        addView(texts, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
            Gravity.CENTER_VERTICAL, 56, 0, 84, 0));

        final TextView btn = text(context, 14, 0xFFFFFFFF, true);
        btn.setText(MonikaTabs.isVi() ? "Xem" : "View");
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(16), 0, dp(16), 0);
        final android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(accent);
        bg.setCornerRadius(dp(16));
        btn.setBackground(bg);
        addView(btn, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, 32, Gravity.END | Gravity.CENTER_VERTICAL));
        setOnClickListener(v -> MonikaTabs.openActivityTab());
    }

    private static TextView text(Context context, float sp, int color, boolean bold) {
        final TextView tv = new TextView(context);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setTypeface(bold ? AndroidUtilities.bold() : Typeface.DEFAULT);
        return tv;
    }

    private void refresh() {
        final MonikaProgress.State s = MonikaProgress.update(account);
        final boolean vi = MonikaTabs.isVi();
        title.setText(vi ? s.pending + " việc cần bạn trả lời" : s.pending + " need your reply");
        sub.setText(vi ? "Đã xong " + s.done + "/" + (s.done + s.pending) + " hôm nay"
            : s.done + "/" + (s.done + s.pending) + " done today");
        ring.set(s.pending, s.done + s.pending > 0 ? (float) s.done / (s.done + s.pending) : 1f);
        host.setViewVisible(this, s.pending > 0);
    }

    private void schedule() {
        AndroidUtilities.cancelRunOnUIThread(refresh);
        AndroidUtilities.runOnUIThread(refresh, 400);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        final NotificationCenter nc = NotificationCenter.getInstance(account);
        nc.addObserver(this, NotificationCenter.dialogsNeedReload);
        nc.addObserver(this, NotificationCenter.messagesRead);
        nc.addObserver(this, NotificationCenter.didReceiveNewMessages);
        nc.addObserver(this, NotificationCenter.updateInterfaces);
        refresh();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        final NotificationCenter nc = NotificationCenter.getInstance(account);
        nc.removeObserver(this, NotificationCenter.dialogsNeedReload);
        nc.removeObserver(this, NotificationCenter.messagesRead);
        nc.removeObserver(this, NotificationCenter.didReceiveNewMessages);
        nc.removeObserver(this, NotificationCenter.updateInterfaces);
        AndroidUtilities.cancelRunOnUIThread(refresh);
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.updateInterfaces) {
            final int mask = args.length > 0 && args[0] instanceof Integer ? (Integer) args[0] : 0;
            if ((mask & org.telegram.messenger.MessagesController.UPDATE_MASK_READ_DIALOG_MESSAGE) == 0) {
                return;
            }
        }
        schedule();
    }

    /** Vòng tròn tiến độ, số việc còn lại ở giữa. */
    private static final class Ring extends View {
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint num = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF();
        private int count;
        private float progress;

        Ring(Context context, int accent) {
            super(context);
            track.setStyle(Paint.Style.STROKE);
            track.setStrokeWidth(dp(4));
            track.setColor((accent & 0x00FFFFFF) | 0x33000000);
            arc.setStyle(Paint.Style.STROKE);
            arc.setStrokeWidth(dp(4));
            arc.setStrokeCap(Paint.Cap.ROUND);
            arc.setColor(accent);
            num.setTextAlign(Paint.Align.CENTER);
            num.setTextSize(dp(15));
            num.setTypeface(AndroidUtilities.bold());
            num.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        }

        void set(int count, float progress) {
            this.count = count;
            this.progress = progress;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            final float pad = dp(4);
            box.set(pad, pad, getWidth() - pad, getHeight() - pad);
            canvas.drawArc(box, 0, 360, false, track);
            if (progress > 0) {
                canvas.drawArc(box, -90, 360 * progress, false, arc);
            }
            final String t = String.valueOf(count);
            canvas.drawText(t, getWidth() / 2f, getHeight() / 2f - (num.ascent() + num.descent()) / 2f, num);
        }
    }
}
