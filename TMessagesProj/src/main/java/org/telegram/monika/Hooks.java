package org.telegram.monika;

import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;

import java.util.ArrayList;

/** Điểm vào duy nhất cho các hook [MONIKA] trong code gốc. Mọi hàm đều bọc try/catch: lỗi Monika không được làm hỏng Telegram. */
public final class Hooks {
    private Hooks() {
    }

    public static void onNewMessages(int account, ArrayList<MessageObject> messages) {
        try {
            ActivityCollector.onNewMessages(account, messages);
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    public static void onReactions(int account, long dialogId, int messageId, TLRPC.TL_messageReactions reactions) {
        try {
            ActivityCollector.onReactions(account, dialogId, messageId, reactions);
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    public static void onMentionsRead(int account, long dialogId) {
        try {
            MonikaDb.markMentionsReadInDialog(account, dialogId);
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    public static void onReactionsRead(int account, long dialogId) {
        try {
            MonikaDb.markReactionsReadInDialog(account, dialogId);
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    public static void onMessageContentRead(int account, MessageObject messageObject) {
        try {
            if (messageObject != null && messageObject.messageOwner != null && messageObject.messageOwner.mentioned) {
                MonikaDb.markMessageRead(account, messageObject.getDialogId(), messageObject.getId());
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    /** Gắn ảnh đại diện vào góc phải thanh trên của danh sách chat và khởi động backfill (chuông nằm ở thanh dưới). */
    public static ActionBarMenuItem onDialogsMenu(BaseFragment fragment, ActionBarMenu menu, int account) {
        ActionBarMenuItem item = null;
        try {
            item = MonikaAvatarButton.attach(fragment, menu, account);
        } catch (Throwable e) {
            FileLog.e(e);
        }
        try {
            Backfill.start(account, 0);
        } catch (Throwable e) {
            FileLog.e(e);
        }
        return item;
    }
}
