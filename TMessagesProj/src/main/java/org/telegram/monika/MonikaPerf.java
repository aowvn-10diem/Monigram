package org.telegram.monika;

import org.telegram.messenger.LiteMode;

/** Mặc định hiệu năng của Monigram: giảm hiệu ứng nặng (hạt, làm mờ, thu phóng, bay tin) nhưng giữ sticker/emoji động. */
public final class MonikaPerf {
    private MonikaPerf() {
    }

    /**
     * Chỉ áp cho giá trị mặc định (người dùng chưa chỉnh trong Cài đặt > Tiết kiệm pin/Hiệu năng).
     * Lấy mức Trung bình rồi tắt các cờ tốn GPU nhất.
     */
    public static int defaultLiteMode(int platformDefault, int mediumPreset) {
        final int heavy = LiteMode.FLAG_PARTICLES | LiteMode.FLAG_CHAT_THANOS | LiteMode.FLAG_CALLS_ANIMATIONS
            | LiteMode.FLAG_CHAT_BLUR | LiteMode.FLAG_CHAT_SCALE | LiteMode.FLAG_CHAT_BACKGROUND;
        return (platformDefault & mediumPreset) & ~heavy | (platformDefault & LiteMode.FLAG_LIQUID_GLASS);
    }
}
