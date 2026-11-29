package org.telegram.monika;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.MainTabsActivity;

import java.util.ArrayList;
import java.util.Collections;

import static org.telegram.messenger.AndroidUtilities.dp;

/**
 * Tab "Hoạt động": gom các cuộc chat đang có tin nhắc đến bạn hoặc trả lời bạn chưa đọc ("Cần bạn").
 * Nguồn dữ liệu là cờ unread_mentions_count của Telegram (H1: reply cũng bật cờ này), không cần DB riêng.
 * Chạm một dòng để mở chat; đọc xong thì dòng tự biến mất.
 */
public class MonikaActivityFragment extends BaseFragment implements NotificationCenter.NotificationCenterDelegate, MainTabsActivity.TabFragmentDelegate {

    private static final class Item {
        long dialogId;
        TLObject peer;
        String title;
        CharSequence preview;
        int date;
        int count;
    }

    private final ArrayList<Item> items = new ArrayList<>();
    private RecyclerListView listView;
    private Adapter adapter;
    private int insetTop;
    private int insetBottom;
    private NotificationCenter.ObserversGroup observers;

    private static boolean isVi() {
        try {
            LocaleController.LocaleInfo info = LocaleController.getInstance().getCurrentLocaleInfo();
            return info != null && "vi".equals(info.shortName);
        } catch (Throwable ignore) {
            return false;
        }
    }

    /** Nhãn tab dưới đáy. */
    public static String tabLabel() {
        return isVi() ? "Hoạt động" : "Activity";
    }

    /** Số cuộc chat đang cần bạn (dùng làm huy hiệu trên tab). */
    public static int countPending(int account) {
        int n = 0;
        try {
            for (TLRPC.Dialog d : org.telegram.messenger.MessagesController.getInstance(account).getAllDialogs()) {
                if (d != null && d.unread_mentions_count > 0) {
                    n++;
                }
            }
        } catch (Throwable ignore) {
        }
        return n;
    }

    public MonikaActivityFragment(Bundle args) {
        super(args);
    }

    @Override
    public boolean onFragmentCreate() {
        super.onFragmentCreate();
        observers = getNotificationCenter().createObserversGroup(this)
                .add(NotificationCenter.dialogsNeedReload)
                .add(NotificationCenter.updateInterfaces)
                .add(NotificationCenter.messagesRead)
                .add(NotificationCenter.didReceiveNewMessages);
        return true;
    }

    @Override
    public void onFragmentDestroy() {
        if (observers != null) {
            observers.removeAllObservers();
            observers = null;
        }
        super.onFragmentDestroy();
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.updateInterfaces && args.length > 0 && args[0] instanceof Integer
                && (((Integer) args[0]) & org.telegram.messenger.MessagesController.UPDATE_MASK_READ_DIALOG_MESSAGE) == 0) {
            return; // updateInterfaces bắn rất dày (ví dụ khi ai đó đang gõ), chỉ nạp lại khi tin cuối đổi
        }
        reload();
    }

    @Override
    public View createView(Context context) {
        actionBar.setTitle(tabLabel());
        actionBar.setAllowOverlayTitle(false);

        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        fragmentView = root;

        listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context, RecyclerView.VERTICAL, false));
        listView.setClipToPadding(false);
        listView.setAdapter(adapter = new Adapter(context));
        listView.setOnItemClickListener((view, position) -> {
            final int index = position - 1;
            if (index < 0 || index >= items.size()) {
                return;
            }
            final Item item = items.get(index);
            Bundle args = new Bundle();
            if (DialogObject.isUserDialog(item.dialogId)) {
                args.putLong("user_id", item.dialogId);
            } else {
                args.putLong("chat_id", -item.dialogId);
            }
            presentFragment(new ChatActivity(args));
        });
        root.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            final Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            insetTop = bars.top;
            insetBottom = bars.bottom;
            updatePadding();
            return insets;
        });
        updatePadding();
        reload();
        return fragmentView;
    }

    private void updatePadding() {
        if (listView == null) {
            return;
        }
        final int top = Math.max(AndroidUtilities.statusBarHeight, insetTop) + ActionBar.getCurrentActionBarHeight();
        final int bottom = insetBottom + dp(DialogsActivity.MAIN_TABS_HEIGHT_WITH_MARGINS) + dp(8);
        listView.setPadding(0, top, 0, bottom);
    }

    @Override
    public void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        items.clear();
        try {
            final org.telegram.messenger.MessagesController mc = getMessagesController();
            for (TLRPC.Dialog d : mc.getAllDialogs()) {
                if (d == null || d.unread_mentions_count <= 0) {
                    continue;
                }
                final Item it = new Item();
                it.dialogId = d.id;
                it.count = d.unread_mentions_count;
                if (DialogObject.isUserDialog(d.id)) {
                    final TLRPC.User user = mc.getUser(d.id);
                    it.peer = user;
                    it.title = user != null ? UserObject.getUserName(user) : "";
                } else {
                    final TLRPC.Chat chat = mc.getChat(-d.id);
                    it.peer = chat;
                    it.title = chat != null ? chat.title : "";
                }
                final ArrayList<MessageObject> arr = mc.dialogMessage.get(d.id);
                final MessageObject last = arr != null && !arr.isEmpty() ? arr.get(0) : null;
                it.preview = last != null && last.messageText != null ? last.messageText : "";
                it.date = last != null && last.messageOwner != null ? last.messageOwner.date : d.last_message_date;
                items.add(it);
            }
            Collections.sort(items, (a, b) -> Integer.compare(b.date, a.date));
        } catch (Throwable e) {
            org.telegram.messenger.FileLog.e(e);
        }
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    @Override
    public boolean canParentTabsSlide(MotionEvent ev, boolean forward) {
        return true;
    }

    @Override
    public void onParentScrollToTop() {
        if (listView != null) {
            listView.smoothScrollToPosition(0);
        }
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

    private final class Adapter extends RecyclerListView.SelectionAdapter {
        private final Context context;

        Adapter(Context context) {
            this.context = context;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return holder.getItemViewType() == 1;
        }

        @Override
        public int getItemCount() {
            return items.size() + 1;
        }

        @Override
        public int getItemViewType(int position) {
            return position == 0 ? 0 : 1;
        }

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            final View view = viewType == 0 ? new HeaderView(context) : new RowView(context);
            view.setLayoutParams(new RecyclerView.LayoutParams(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            if (holder.itemView instanceof HeaderView) {
                ((HeaderView) holder.itemView).bind(items.size());
            } else if (holder.itemView instanceof RowView) {
                ((RowView) holder.itemView).bind(items.get(position - 1));
            }
        }
    }

    /** Đầu danh sách: đếm việc còn treo, hoặc lời khen khi đã xong hết. */
    private static final class HeaderView extends LinearLayout {
        private final TextView title;
        private final TextView sub;

        HeaderView(Context context) {
            super(context);
            setOrientation(VERTICAL);
            setPadding(dp(20), dp(14), dp(20), dp(14));
            title = text(context, 20, Theme.getColor(Theme.key_windowBackgroundWhiteBlackText), true);
            title.setSingleLine(false);
            sub = text(context, 14, Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), false);
            sub.setSingleLine(false);
            addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            addView(sub, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 4, 0, 0));
        }

        void bind(int count) {
            final boolean vi = isVi();
            if (count > 0) {
                title.setText(vi ? count + " việc cần bạn trả lời" : count + " need your reply");
                sub.setText(vi ? "Tin nhắn tag bạn hoặc trả lời bạn chưa đọc" : "Unread mentions and replies to you");
            } else {
                title.setText(vi ? "Đã xong hết" : "All caught up");
                sub.setText(vi ? "Không còn tin nào đang chờ bạn trả lời" : "Nothing is waiting for your reply");
            }
        }
    }

    private final class RowView extends LinearLayout {
        private final BackupImageView avatar;
        private final AvatarDrawable avatarDrawable = new AvatarDrawable();
        private final TextView name;
        private final TextView time;
        private final TextView preview;
        private final TextView badge;

        RowView(Context context) {
            super(context);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(dp(16), dp(8), dp(16), dp(8));
            setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));

            avatar = new BackupImageView(context);
            avatar.setRoundRadius(dp(26));
            addView(avatar, LayoutHelper.createLinear(52, 52, 0, 0, 14, 0));

            final LinearLayout col = new LinearLayout(context);
            col.setOrientation(VERTICAL);
            final LinearLayout top = new LinearLayout(context);
            top.setOrientation(HORIZONTAL);
            name = text(context, 16, Theme.getColor(Theme.key_chats_name), true);
            time = text(context, 12.5f, Theme.getColor(Theme.key_chats_date), false);
            top.addView(name, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
            top.addView(time, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 8, 0, 0, 0));
            preview = text(context, 14.5f, Theme.getColor(Theme.key_chats_message), false);
            col.addView(top, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            col.addView(preview, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 3, 0, 0));
            addView(col, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

            badge = text(context, 12, 0xFFFFFFFF, true);
            badge.setGravity(Gravity.CENTER);
            badge.setMinWidth(dp(22));
            badge.setPadding(dp(7), 0, dp(7), 0);
            final GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(11));
            bg.setColor(Theme.getColor(Theme.key_chats_unreadCounter));
            badge.setBackground(bg);
            addView(badge, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 22, 10, 0, 0, 0));
        }

        void bind(Item item) {
            avatarDrawable.setInfo(item.dialogId, item.title, null);
            avatarDrawable.setInfo(currentAccount, item.peer);
            avatar.setForUserOrChat(item.peer, avatarDrawable);
            name.setText(item.title);
            time.setText(LocaleController.stringForMessageListDate(item.date));
            preview.setText(item.preview);
            badge.setText(String.valueOf(item.count));
        }
    }
}
