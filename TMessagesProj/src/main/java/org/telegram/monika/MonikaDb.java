package org.telegram.monika;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** SQLite riêng của Monigram (monika.db), tách khỏi cache4.db của Telegram. Mọi thao tác chạy trên 1 luồng nền. */
public final class MonikaDb extends SQLiteOpenHelper {
    public static final int FILTER_ALL = -1;

    public static final class Item {
        public long id;
        public int account;
        public int type;
        public long dialogId;
        public int messageId;
        public long topicId;
        public long senderId;
        public String reaction;
        public String snippet;
        public int date;
        public boolean isRead;
        public int source; // 0 realtime, 1 backfill
    }

    public interface Listener {
        void onChanged();
    }

    public interface Callback<T> {
        void done(T result);
    }

    private static MonikaDb instance;
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static final CopyOnWriteArrayList<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    private static synchronized MonikaDb get() {
        if (instance == null) {
            instance = new MonikaDb(ApplicationLoader.applicationContext);
        }
        return instance;
    }

    private MonikaDb(Context context) {
        super(context, "monika.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE activity_item (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "account INTEGER NOT NULL," +
                "type INTEGER NOT NULL," +
                "dialog_id INTEGER NOT NULL," +
                "message_id INTEGER NOT NULL," +
                "topic_id INTEGER," +
                "sender_id INTEGER NOT NULL," +
                "reaction TEXT," +
                "snippet TEXT," +
                "date INTEGER NOT NULL," +
                "is_read INTEGER NOT NULL DEFAULT 0," +
                "source INTEGER NOT NULL," +
                "UNIQUE(account, dialog_id, message_id, type, sender_id))");
        db.execSQL("CREATE INDEX idx_activity_date ON activity_item(account, date DESC)");
        db.execSQL("CREATE TABLE kv (k TEXT PRIMARY KEY, v TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
    }

    public static void addListener(Listener l) {
        LISTENERS.addIfAbsent(l);
    }

    public static void removeListener(Listener l) {
        LISTENERS.remove(l);
    }

    private static void notifyChanged() {
        AndroidUtilities.runOnUIThread(() -> {
            for (Listener l : LISTENERS) {
                try {
                    l.onChanged();
                } catch (Throwable e) {
                    FileLog.e(e);
                }
            }
        });
    }

    private static void io(Runnable r) {
        IO.execute(() -> {
            try {
                r.run();
            } catch (Throwable e) {
                FileLog.e(e);
            }
        });
    }

    /** Ghi hàng loạt trong 1 transaction; trùng khóa UNIQUE thì bỏ qua. */
    public static void insertAll(List<Item> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        io(() -> {
            SQLiteDatabase db = get().getWritableDatabase();
            int inserted = 0;
            db.beginTransaction();
            try {
                for (Item it : items) {
                    ContentValues cv = new ContentValues();
                    cv.put("account", it.account);
                    cv.put("type", it.type);
                    cv.put("dialog_id", it.dialogId);
                    cv.put("message_id", it.messageId);
                    cv.put("topic_id", it.topicId);
                    cv.put("sender_id", it.senderId);
                    cv.put("reaction", it.reaction);
                    cv.put("snippet", it.snippet);
                    cv.put("date", it.date);
                    cv.put("is_read", it.isRead ? 1 : 0);
                    cv.put("source", it.source);
                    if (db.insertWithOnConflict("activity_item", null, cv, SQLiteDatabase.CONFLICT_IGNORE) != -1) {
                        inserted++;
                    }
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
            if (inserted > 0) {
                notifyChanged();
            }
        });
    }

    /** @param filter FILTER_ALL hoặc một loại (MENTION/REPLY/REACTION) */
    public static void query(int account, int filter, boolean unreadOnly, int limit, Callback<List<Item>> cb) {
        io(() -> {
            ArrayList<Item> list = new ArrayList<>();
            StringBuilder where = new StringBuilder("account=?");
            ArrayList<String> args = new ArrayList<>();
            args.add(String.valueOf(account));
            if (filter != FILTER_ALL) {
                where.append(" AND type=?");
                args.add(String.valueOf(filter));
            }
            if (unreadOnly) {
                where.append(" AND is_read=0");
            }
            try (Cursor c = get().getReadableDatabase().query("activity_item", null, where.toString(),
                    args.toArray(new String[0]), null, null, "date DESC, id DESC", String.valueOf(limit))) {
                while (c.moveToNext()) {
                    Item it = new Item();
                    it.id = c.getLong(c.getColumnIndexOrThrow("id"));
                    it.account = c.getInt(c.getColumnIndexOrThrow("account"));
                    it.type = c.getInt(c.getColumnIndexOrThrow("type"));
                    it.dialogId = c.getLong(c.getColumnIndexOrThrow("dialog_id"));
                    it.messageId = c.getInt(c.getColumnIndexOrThrow("message_id"));
                    it.topicId = c.getLong(c.getColumnIndexOrThrow("topic_id"));
                    it.senderId = c.getLong(c.getColumnIndexOrThrow("sender_id"));
                    it.reaction = c.getString(c.getColumnIndexOrThrow("reaction"));
                    it.snippet = c.getString(c.getColumnIndexOrThrow("snippet"));
                    it.date = c.getInt(c.getColumnIndexOrThrow("date"));
                    it.isRead = c.getInt(c.getColumnIndexOrThrow("is_read")) != 0;
                    it.source = c.getInt(c.getColumnIndexOrThrow("source"));
                    list.add(it);
                }
            }
            AndroidUtilities.runOnUIThread(() -> cb.done(list));
        });
    }

    public static void unreadCount(int account, Callback<Integer> cb) {
        io(() -> {
            int n = 0;
            try (Cursor c = get().getReadableDatabase().rawQuery(
                    "SELECT COUNT(*) FROM activity_item WHERE account=? AND is_read=0", new String[]{String.valueOf(account)})) {
                if (c.moveToFirst()) {
                    n = c.getInt(0);
                }
            }
            final int count = n;
            AndroidUtilities.runOnUIThread(() -> cb.done(count));
        });
    }

    private static void update(String where, String[] args) {
        io(() -> {
            ContentValues cv = new ContentValues();
            cv.put("is_read", 1);
            int n = get().getWritableDatabase().update("activity_item", cv, where + " AND is_read=0", args);
            if (n > 0) {
                notifyChanged();
            }
        });
    }

    public static void markRead(long id) {
        update("id=?", new String[]{String.valueOf(id)});
    }

    public static void markAllRead(int account) {
        update("account=?", new String[]{String.valueOf(account)});
    }

    /** Đã đọc mọi MENTION/REPLY của một chat (khi hệ thống đánh dấu đã đọc cả chat). */
    public static void markMentionsReadInDialog(int account, long dialogId) {
        update("account=? AND dialog_id=? AND type IN (0,1)", new String[]{String.valueOf(account), String.valueOf(dialogId)});
    }

    public static void markReactionsReadInDialog(int account, long dialogId) {
        update("account=? AND dialog_id=? AND type=2", new String[]{String.valueOf(account), String.valueOf(dialogId)});
    }

    /** Người dùng cuộn qua một tin có tag/reply: đánh dấu riêng tin đó. */
    public static void markMessageRead(int account, long dialogId, int messageId) {
        update("account=? AND dialog_id=? AND message_id=? AND type IN (0,1)",
                new String[]{String.valueOf(account), String.valueOf(dialogId), String.valueOf(messageId)});
    }
}
