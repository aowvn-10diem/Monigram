package org.telegram.monika;

/** Logic thuần Java (không phụ thuộc Android) để phân loại một tin đến thành MENTION / REPLY / không gì cả. */
public final class Classifier {
    public static final int NONE = -1;
    public static final int MENTION = 0;
    public static final int REPLY = 1;
    public static final int REACTION = 2;

    private Classifier() {
    }

    /**
     * @param out               tin do chính mình gửi
     * @param mentioned         cờ `mentioned` do server đặt (H1: reply vào tin của mình cũng bật cờ này)
     * @param hasReplyTo        tin có reply_to
     * @param repliedSenderId   người gửi tin được reply nếu biết, ngược lại 0
     * @param mentionsMeByEntity trong nội dung có @username hoặc mention-name trỏ tới mình
     * @param selfId            id tài khoản của mình
     */
    public static int classify(boolean out, boolean mentioned, boolean hasReplyTo, long repliedSenderId,
                               boolean mentionsMeByEntity, long selfId) {
        if (out) {
            return NONE;
        }
        if (selfId != 0 && repliedSenderId == selfId) {
            return REPLY;
        }
        if (mentioned) {
            if (hasReplyTo && !mentionsMeByEntity) {
                return REPLY;
            }
            return MENTION;
        }
        return NONE;
    }
}
