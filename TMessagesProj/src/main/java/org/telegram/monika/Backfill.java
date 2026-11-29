package org.telegram.monika;

import android.text.TextUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;

/**
 * Lấy tag/reaction CHƯA ĐỌC đã có sẵn trên server (v1: mỗi lần mở app, mỗi tài khoản một lượt,
 * tối đa 50 mục mỗi chat, 1 request mỗi ~1,2 giây, gặp FLOOD_WAIT thì chờ rồi thử lại 1 lần).
 * Chưa lưu offset để chạy tiếp qua lần mở sau; trùng bản ghi đã được chặn bởi UNIQUE trong MonikaDb.
 */
final class Backfill {
    private static final boolean[] STARTED = new boolean[UserConfig.MAX_ACCOUNT_COUNT];
    private static final int PACE_MS = 1200;
    private static final int PAGE = 50;

    private static final class Job {
        final long dialogId;
        final boolean reactions;
        boolean retried;

        Job(long dialogId, boolean reactions) {
            this.dialogId = dialogId;
            this.reactions = reactions;
        }
    }

    private Backfill() {
    }

    static void start(int account, int attempt) {
        if (account < 0 || account >= STARTED.length || STARTED[account]) {
            return;
        }
        MessagesController mc = MessagesController.getInstance(account);
        if (!UserConfig.getInstance(account).isClientActivated()) {
            return;
        }
        if (!mc.dialogsLoaded) {
            if (attempt < 12) {
                AndroidUtilities.runOnUIThread(() -> start(account, attempt + 1), 3000);
            }
            return;
        }
        STARTED[account] = true;
        ArrayList<Job> queue = new ArrayList<>();
        ArrayList<TLRPC.Dialog> all = new ArrayList<>(mc.getAllDialogs());
        for (int i = 0; i < all.size(); i++) {
            TLRPC.Dialog d = all.get(i);
            if (d == null) {
                continue;
            }
            if (d.unread_mentions_count > 0) {
                queue.add(new Job(d.id, false));
            }
            if (d.unread_reactions_count > 0) {
                queue.add(new Job(d.id, true));
            }
        }
        next(account, queue, 0);
    }

    private static void next(int account, ArrayList<Job> queue, int index) {
        if (index >= queue.size()) {
            return;
        }
        Job job = queue.get(index);
        run(account, job, () -> AndroidUtilities.runOnUIThread(() -> next(account, queue, index + 1), PACE_MS));
    }

    private static void run(int account, Job job, Runnable done) {
        MessagesController mc = MessagesController.getInstance(account);
        TLRPC.InputPeer peer = mc.getInputPeer(job.dialogId);
        if (peer == null || peer instanceof TLRPC.TL_inputPeerEmpty) {
            done.run();
            return;
        }
        TLObject req;
        if (job.reactions) {
            TLRPC.TL_messages_getUnreadReactions r = new TLRPC.TL_messages_getUnreadReactions();
            r.peer = peer;
            r.limit = PAGE;
            req = r;
        } else {
            TLRPC.TL_messages_getUnreadMentions r = new TLRPC.TL_messages_getUnreadMentions();
            r.peer = peer;
            r.limit = PAGE;
            req = r;
        }
        ConnectionsManager.getInstance(account).sendRequest(req, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            try {
                if (error != null) {
                    int wait = floodWait(error.text);
                    if (wait > 0 && !job.retried) {
                        job.retried = true;
                        AndroidUtilities.runOnUIThread(() -> run(account, job, done), (long) (wait * 1100L));
                        return;
                    }
                } else if (response instanceof TLRPC.messages_Messages) {
                    ingest(account, job, (TLRPC.messages_Messages) response);
                }
            } catch (Throwable e) {
                FileLog.e(e);
            }
            done.run();
        }));
    }

    private static void ingest(int account, Job job, TLRPC.messages_Messages res) {
        MessagesController mc = MessagesController.getInstance(account);
        mc.putUsers(res.users, false);
        mc.putChats(res.chats, false);
        long self = UserConfig.getInstance(account).getClientUserId();
        ArrayList<MonikaDb.Item> out = new ArrayList<>();
        for (int i = 0; i < res.messages.size(); i++) {
            TLRPC.Message m = res.messages.get(i);
            if (m == null) {
                continue;
            }
            if (job.reactions) {
                if (m.reactions != null) {
                    String s = TextUtils.isEmpty(m.message) ? null : m.message.replace('\n', ' ');
                    if (s != null && s.length() > 200) {
                        s = s.substring(0, 200);
                    }
                    ActivityCollector.collectReactions(account, MessageObject.getDialogId(m), m.id, m.reactions, self,
                            ActivityCollector.SOURCE_BACKFILL, s, out);
                }
            } else {
                // người gửi tin được reply chưa biết: để Classifier dựa vào cờ mentioned của server
                MonikaDb.Item it = ActivityCollector.fromMessage(account, m, 0, ActivityCollector.SOURCE_BACKFILL);
                if (it != null) {
                    out.add(it);
                }
            }
        }
        MonikaDb.insertAll(out);
    }

    private static int floodWait(String text) {
        if (text != null && text.startsWith("FLOOD_WAIT_")) {
            try {
                return Integer.parseInt(text.substring("FLOOD_WAIT_".length()));
            } catch (NumberFormatException ignore) {
            }
        }
        return 0;
    }
}
