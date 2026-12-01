package org.telegram.monika;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessagesController;
import org.telegram.tgnet.TLRPC;

import java.util.Calendar;
import java.util.HashSet;
import java.util.Set;

/**
 * Đếm "đã xong hôm nay": mỗi lần cập nhật, cuộc chat nào từng cần bạn mà nay hết cờ @/reply thì tính là xong.
 * Lưu cục bộ theo tài khoản, tự reset khi sang ngày mới.
 */
public final class MonikaProgress {

    public static final class State {
        public int pending;
        public int done;
    }

    private MonikaProgress() {
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("monika_progress", Context.MODE_PRIVATE);
    }

    private static int today() {
        final Calendar c = Calendar.getInstance();
        return c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR);
    }

    public static synchronized State update(int account) {
        final Set<String> now = new HashSet<>();
        final SharedPreferences stored = prefs();
        try {
            if (!MessagesController.getInstance(account).dialogsLoaded) {
                // danh sách chat chưa tải xong: giữ nguyên số liệu đã lưu, không ghi đè
                final State s = new State();
                final boolean sameDay = stored.getInt("day" + account, 0) == today();
                s.pending = stored.getStringSet("ids" + account, new HashSet<>()).size();
                s.done = sameDay ? stored.getInt("done" + account, 0) : 0;
                return s;
            }
            for (TLRPC.Dialog d : MessagesController.getInstance(account).getAllDialogs()) {
                if (d != null && d.unread_mentions_count > 0) {
                    now.add(String.valueOf(d.id));
                }
            }
        } catch (Throwable ignore) {
        }
        final SharedPreferences p = prefs();
        final String kDay = "day" + account, kIds = "ids" + account, kDone = "done" + account;
        final int day = today();
        int done = p.getInt(kDone, 0);
        final Set<String> prev = p.getStringSet(kIds, new HashSet<>());
        if (p.getInt(kDay, 0) != day) {
            done = 0;
        } else {
            for (String id : prev) {
                if (!now.contains(id)) {
                    done++;
                }
            }
        }
        p.edit().putInt(kDay, day).putInt(kDone, done).putStringSet(kIds, new HashSet<>(now)).apply();
        final State s = new State();
        s.pending = now.size();
        s.done = done;
        return s;
    }
}
