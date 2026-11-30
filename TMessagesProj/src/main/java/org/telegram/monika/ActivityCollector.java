package org.telegram.monika;

import android.text.TextUtils;

import org.telegram.messenger.MessageObject;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;

/** Nhận tin/reaction từ các hook, phân loại rồi ghi vào MonikaDb. */
final class ActivityCollector {
    static final int SOURCE_REALTIME = 0;
    static final int SOURCE_BACKFILL = 1;

    private ActivityCollector() {
    }

    static void onNewMessages(int account, ArrayList<MessageObject> messages) {
        if (messages == null || messages.isEmpty()) {
            return;
        }
        ArrayList<MonikaDb.Item> out = new ArrayList<>();
        for (int i = 0; i < messages.size(); i++) {
            MessageObject mo = messages.get(i);
            if (mo == null || mo.messageOwner == null) {
                continue;
            }
            long repliedSender = 0;
            if (mo.replyMessageObject != null && mo.replyMessageObject.messageOwner != null) {
                repliedSender = MessageObject.getFromChatId(mo.replyMessageObject.messageOwner);
            }
            MonikaDb.Item item = fromMessage(account, mo.messageOwner, repliedSender, SOURCE_REALTIME);
            if (item != null) {
                out.add(item);
            }
        }
        MonikaDb.insertAll(out);
    }

    /** Phân loại một tin; trả null nếu không phải tag/reply với mình. */
    static MonikaDb.Item fromMessage(int account, TLRPC.Message msg, long repliedSenderId, int source) {
        if (msg == null) {
            return null;
        }
        long self = UserConfig.getInstance(account).getClientUserId();
        boolean hasReplyTo = msg.reply_to != null && msg.reply_to.reply_to_msg_id != 0;
        int type = Classifier.classify(msg.out, msg.mentioned, hasReplyTo, repliedSenderId, mentionsMe(account, msg), self);
        if (type == Classifier.NONE) {
            return null;
        }
        MonikaDb.Item it = new MonikaDb.Item();
        it.account = account;
        it.type = type;
        it.dialogId = MessageObject.getDialogId(msg);
        it.messageId = msg.id;
        it.senderId = MessageObject.getFromChatId(msg);
        it.snippet = snippet(msg);
        it.date = msg.date;
        it.source = source;
        return it;
    }

    static void onReactions(int account, long dialogId, int messageId, TLRPC.TL_messageReactions reactions) {
        if (reactions == null || reactions.recent_reactions == null) {
            return;
        }
        long self = UserConfig.getInstance(account).getClientUserId();
        ArrayList<MonikaDb.Item> out = new ArrayList<>();
        collectReactions(account, dialogId, messageId, reactions, self, SOURCE_REALTIME, null, out);
        MonikaDb.insertAll(out);
    }

    static void collectReactions(int account, long dialogId, int messageId, TLRPC.TL_messageReactions reactions,
                                 long self, int source, String snippet, ArrayList<MonikaDb.Item> out) {
        for (int i = 0; i < reactions.recent_reactions.size(); i++) {
            TLRPC.MessagePeerReaction r = reactions.recent_reactions.get(i);
            if (r == null || !r.unread || r.peer_id == null) {
                continue;
            }
            long sender = MessageObject.getPeerId(r.peer_id);
            if (sender == self) {
                continue;
            }
            MonikaDb.Item it = new MonikaDb.Item();
            it.account = account;
            it.type = Classifier.REACTION;
            it.dialogId = dialogId;
            it.messageId = messageId;
            it.senderId = sender;
            it.reaction = emojiOf(r.reaction);
            it.snippet = snippet;
            it.date = r.date;
            it.source = source;
            out.add(it);
        }
    }

    private static String emojiOf(TLRPC.Reaction reaction) {
        if (reaction instanceof TLRPC.TL_reactionEmoji) {
            return ((TLRPC.TL_reactionEmoji) reaction).emoticon;
        }
        return "★";
    }

    private static String snippet(TLRPC.Message msg) {
        String s = msg.message;
        if (TextUtils.isEmpty(s)) {
            return null;
        }
        s = s.replace('\n', ' ');
        return s.length() > 200 ? s.substring(0, 200) : s;
    }

    private static boolean mentionsMe(int account, TLRPC.Message msg) {
        if (msg.entities == null || msg.entities.isEmpty()) {
            return false;
        }
        TLRPC.User me = UserConfig.getInstance(account).getCurrentUser();
        if (me == null) {
            return false;
        }
        for (int i = 0; i < msg.entities.size(); i++) {
            TLRPC.MessageEntity e = msg.entities.get(i);
            if (e instanceof TLRPC.TL_messageEntityMentionName && ((TLRPC.TL_messageEntityMentionName) e).user_id == me.id) {
                return true;
            }
            if (e instanceof TLRPC.TL_messageEntityMention && msg.message != null) {
                int end = e.offset + e.length;
                if (e.offset >= 0 && end <= msg.message.length()) {
                    String tag = msg.message.substring(e.offset, end);
                    if (tag.startsWith("@") && tag.length() > 1 && hasUsername(me, tag.substring(1))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean hasUsername(TLRPC.User me, String name) {
        if (me.username != null && me.username.equalsIgnoreCase(name)) {
            return true;
        }
        if (me.usernames != null) {
            for (int i = 0; i < me.usernames.size(); i++) {
                TLRPC.TL_username u = me.usernames.get(i);
                if (u != null && u.active && u.username != null && u.username.equalsIgnoreCase(name)) {
                    return true;
                }
            }
        }
        return false;
    }
}
