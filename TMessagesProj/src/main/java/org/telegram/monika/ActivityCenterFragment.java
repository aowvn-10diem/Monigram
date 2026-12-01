package org.telegram.monika;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Trung tâm hoạt động: gom nhắc tên, trả lời, reaction của mọi chat vào một màn. */
public class ActivityCenterFragment extends BaseFragment implements MonikaDb.Listener {
    private static final int MENU_READ_ALL = 1;
    private static final int TYPE_HEADER = 0;
    private static final int TYPE_ITEM = 1;

    private final ArrayList<Object> rows = new ArrayList<>();
    private final ArrayList<TextView> chips = new ArrayList<>();
    private int selectedChip = 0; // 0 tất cả, 1 nhắc tên, 2 trả lời, 3 reaction, 4 chưa đọc
    private RecyclerListView listView;
    private Adapter adapter;
    private TextView emptyView;

    @Override
    public boolean onFragmentCreate() {
        MonikaDb.addListener(this);
        return super.onFragmentCreate();
    }

    @Override
    public void onFragmentDestroy() {
        MonikaDb.removeListener(this);
        super.onFragmentDestroy();
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(MonikaStrings.t("ac_title"));
        actionBar.createMenu().addItem(MENU_READ_ALL, R.drawable.msg_markread).setContentDescription(MonikaStrings.t("ac_read_all"));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == MENU_READ_ALL) {
                    MonikaDb.markAllRead(currentAccount);
                }
            }
        });

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        fragmentView = root;

        HorizontalScrollView chipScroll = new HorizontalScrollView(context);
        chipScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chipRow = new LinearLayout(context);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(8), AndroidUtilities.dp(12), AndroidUtilities.dp(8));
        String[] labels = {MonikaStrings.t("ac_f_all"), MonikaStrings.t("ac_f_mention"), MonikaStrings.t("ac_f_reply"),
                MonikaStrings.t("ac_f_reaction"), MonikaStrings.t("ac_f_unread")};
        chips.clear();
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            TextView chip = new TextView(context);
            chip.setText(labels[i]);
            chip.setTextSize(14);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(AndroidUtilities.dp(14), 0, AndroidUtilities.dp(14), 0);
            chip.setOnClickListener(v -> {
                selectedChip = index;
                styleChips();
                reload();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, AndroidUtilities.dp(34));
            lp.rightMargin = AndroidUtilities.dp(8);
            chipRow.addView(chip, lp);
            chips.add(chip);
        }
        chipScroll.addView(chipRow, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(chipScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        styleChips();

        FrameLayout body = new FrameLayout(context);
        listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context, RecyclerView.VERTICAL, false));
        adapter = new Adapter(context);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((view, position) -> {
            if (position >= 0 && position < rows.size() && rows.get(position) instanceof MonikaDb.Item) {
                open((MonikaDb.Item) rows.get(position));
            }
        });
        body.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        emptyView = new TextView(context);
        emptyView.setText(MonikaStrings.t("ac_empty"));
        emptyView.setTextSize(15);
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setPadding(AndroidUtilities.dp(32), 0, AndroidUtilities.dp(32), 0);
        emptyView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        emptyView.setVisibility(View.GONE);
        body.addView(emptyView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        root.addView(body, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 0, 1f));

        reload();
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        reload();
    }

    @Override
    public void onChanged() {
        reload();
    }

    private void styleChips() {
        for (int i = 0; i < chips.size(); i++) {
            boolean on = i == selectedChip;
            TextView c = chips.get(i);
            c.setBackground(Theme.createRoundRectDrawable(AndroidUtilities.dp(17),
                    Theme.getColor(on ? Theme.key_featuredStickers_addButton : Theme.key_graySection)));
            c.setTextColor(Theme.getColor(on ? Theme.key_featuredStickers_buttonText : Theme.key_windowBackgroundWhiteBlackText));
        }
    }

    private void reload() {
        if (listView == null) {
            return;
        }
        int filter = selectedChip >= 1 && selectedChip <= 3 ? selectedChip - 1 : MonikaDb.FILTER_ALL;
        boolean unreadOnly = selectedChip == 4;
        MonikaDb.query(currentAccount, filter, unreadOnly, 300, this::showItems);
    }

    private void showItems(List<MonikaDb.Item> items) {
        if (listView == null) {
            return;
        }
        rows.clear();
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        long today = c.getTimeInMillis() / 1000;
        long yesterday = today - 86400;
        int lastBucket = -1;
        for (MonikaDb.Item it : items) {
            int bucket = it.date >= today ? 0 : it.date >= yesterday ? 1 : 2;
            if (bucket != lastBucket) {
                rows.add(MonikaStrings.t(bucket == 0 ? "ac_today" : bucket == 1 ? "ac_yesterday" : "ac_older"));
                lastBucket = bucket;
            }
            rows.add(it);
        }
        adapter.notifyDataSetChanged();
        emptyView.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void open(MonikaDb.Item it) {
        MonikaDb.markRead(it.id);
        Bundle args = new Bundle();
        if (DialogObject.isUserDialog(it.dialogId)) {
            args.putLong("user_id", it.dialogId);
        } else {
            args.putLong("chat_id", -it.dialogId);
        }
        args.putInt("message_id", it.messageId);
        presentFragment(new ChatActivity(args));
    }

    private final class Adapter extends RecyclerListView.SelectionAdapter {
        private final Context context;

        Adapter(Context context) {
            this.context = context;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return holder.getItemViewType() == TYPE_ITEM;
        }

        @Override
        public int getItemCount() {
            return rows.size();
        }

        @Override
        public int getItemViewType(int position) {
            return rows.get(position) instanceof String ? TYPE_HEADER : TYPE_ITEM;
        }

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View v;
            if (viewType == TYPE_HEADER) {
                HeaderCell h = new HeaderCell(context);
                h.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                v = h;
            } else {
                v = new ItemCell(context);
            }
            v.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return new RecyclerListView.Holder(v);
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            Object row = rows.get(position);
            if (row instanceof String) {
                ((HeaderCell) holder.itemView).setText((String) row);
            } else {
                ((ItemCell) holder.itemView).bind((MonikaDb.Item) row);
            }
        }
    }

    private final class ItemCell extends LinearLayout {
        private final BackupImageView avatar;
        private final TextView title;
        private final TextView subtitle;
        private final TextView time;
        private final View dot;
        private final AvatarDrawable avatarDrawable = new AvatarDrawable();

        ItemCell(Context context) {
            super(context);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(10), AndroidUtilities.dp(16), AndroidUtilities.dp(10));
            setBackground(Theme.getSelectorDrawable(true));

            avatar = new BackupImageView(context);
            avatar.setRoundRadius(AndroidUtilities.dp(22));
            addView(avatar, new LayoutParams(AndroidUtilities.dp(44), AndroidUtilities.dp(44)));

            LinearLayout column = new LinearLayout(context);
            column.setOrientation(VERTICAL);
            LayoutParams colLp = new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            colLp.leftMargin = AndroidUtilities.dp(12);
            colLp.rightMargin = AndroidUtilities.dp(8);
            addView(column, colLp);

            title = new TextView(context);
            title.setTextSize(15);
            title.setMaxLines(2);
            title.setEllipsize(TextUtils.TruncateAt.END);
            title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            column.addView(title, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            subtitle = new TextView(context);
            subtitle.setTextSize(14);
            subtitle.setMaxLines(2);
            subtitle.setEllipsize(TextUtils.TruncateAt.END);
            subtitle.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
            column.addView(subtitle, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            LinearLayout right = new LinearLayout(context);
            right.setOrientation(VERTICAL);
            right.setGravity(Gravity.END);
            time = new TextView(context);
            time.setTextSize(12);
            time.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
            right.addView(time, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            dot = new View(context);
            dot.setBackground(Theme.createRoundRectDrawable(AndroidUtilities.dp(5), Theme.getColor(Theme.key_windowBackgroundWhiteBlueText)));
            LayoutParams dotLp = new LayoutParams(AndroidUtilities.dp(10), AndroidUtilities.dp(10));
            dotLp.topMargin = AndroidUtilities.dp(8);
            right.addView(dot, dotLp);
            addView(right, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        void bind(MonikaDb.Item it) {
            MessagesController mc = MessagesController.getInstance(it.account);
            TLObject sender = it.senderId >= 0 ? mc.getUser(it.senderId) : mc.getChat(-it.senderId);
            String name = nameOf(sender);
            if (sender != null) {
                avatarDrawable.setInfo(it.account, sender);
                avatar.setForUserOrChat(sender, avatarDrawable);
            } else {
                avatarDrawable.setInfo(it.senderId);
                avatar.setImageDrawable(avatarDrawable);
            }

            String action;
            if (it.type == Classifier.REACTION) {
                action = String.format(MonikaStrings.t("ac_reaction"), it.reaction == null ? "" : it.reaction);
            } else {
                action = MonikaStrings.t(it.type == Classifier.REPLY ? "ac_reply" : "ac_mention");
            }
            SpannableStringBuilder sb = new SpannableStringBuilder(name).append(' ').append(action);
            sb.setSpan(new StyleSpan(Typeface.BOLD), 0, name.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            title.setText(sb);
            title.setAlpha(it.isRead ? 0.65f : 1f);

            String chat = null;
            if (!DialogObject.isUserDialog(it.dialogId)) {
                TLRPC.Chat ch = mc.getChat(-it.dialogId);
                chat = ch != null ? ch.title : null;
            }
            String snip = TextUtils.isEmpty(it.snippet) ? "" : it.snippet;
            subtitle.setText(chat == null ? snip : (TextUtils.isEmpty(snip) ? chat : chat + " · " + snip));
            subtitle.setVisibility(TextUtils.isEmpty(subtitle.getText()) ? View.GONE : View.VISIBLE);
            time.setText(LocaleController.stringForMessageListDate(it.date));
            dot.setVisibility(it.isRead ? View.INVISIBLE : View.VISIBLE);
        }

        private String nameOf(TLObject o) {
            if (o instanceof TLRPC.User) {
                return UserObject.getUserName((TLRPC.User) o);
            }
            if (o instanceof TLRPC.Chat) {
                return ((TLRPC.Chat) o).title;
            }
            return MonikaStrings.t("ac_someone");
        }
    }
}
