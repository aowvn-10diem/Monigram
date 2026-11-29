# SPIKE – Phase 0

| Mục | Trạng thái | Kết quả |
|---|---|---|
| H3 nhãn unofficial | XONG 2026-11-29 | Sếp test tay: KHÔNG có cảnh báo unofficial. Go B2B. |
| H1 reply có cờ mentioned | CHỜ TEST TAY | Là hành vi server, không phụ thuộc app. Test bằng Telegram chính thức: xem mục H1 dưới. Code client chỉ đọc cờ `mentioned` do server gửi (xem Điểm hook #5). |
| H2 push FCM | CHỜ FIREBASE | CI đã sẵn sàng nhận secret `GOOGLE_SERVICES_JSON`. Cần sếp tạo Firebase (hướng dẫn trong thread). |
| Bong bóng có sẵn | XONG 2026-11-29 | **CÓ SẴN** trong code upstream, theo đúng nhánh "có sẵn" của PLAN mục 5, không lệch kế hoạch. Chi tiết dưới. |
| Điểm hook | XONG (tĩnh, đã grep) | Danh sách dưới. Số dòng theo bản 13.2.2, sẽ lệch khi sync upstream; check-hooks.sh dựa vào marker, không dựa vào số dòng. |
| Nạp chuỗi dịch | XONG | Chi tiết dưới. |
| check-hooks.yml + scripts/check-hooks.sh | XONG | Đọc dòng `@hook` trong HOOKS.md, báo thiếu marker / marker chưa khai báo. |
| sync-upstream.yml | XONG (chưa chạy thật) | Hàng tuần (thứ Hai) + chạy tay: merge DrKLO/Telegram master vào `sync/<ver>`, chạy check-hooks, mở PR draft; xung đột thì mở issue. Cần bật Settings → Actions → "Allow GitHub Actions to create pull requests". |

## Bong bóng (đã có sẵn)
- Manifest: `TMessagesProj/src/main/AndroidManifest.xml:314-320` — `BubbleActivity` có `allowEmbedded`, `documentLaunchMode=always`, `resizeableActivity`.
- Activity: `org/telegram/ui/BubbleActivity.java:42`.
- Dựng BubbleMetadata: `NotificationsController.java:3668-3729` (`createNotificationShortcut`), gọi ở `:5812`; chặn bởi `unsupportedNotificationShortcut()` `:3663` = `SDK < 29 || !SharedConfig.chatBubbles`.
- Cờ: `SharedConfig.java:288` `chatBubbles = SDK_INT >= 30` — hằng số, không đọc prefs, không có chỗ gán lại.
- **Chưa có UI cài đặt**: `NotificationsSettingsActivity` không nhắc bubble. Phase 5 chỉ cần: biến cờ thành prefs + 3 chế độ + mục cài đặt + màn hướng dẫn cấp quyền.
- Chưa test chạy thật bong bóng trên máy (cần sếp thử ở Phase 5; hiện bản debug có thể đã bung bong bóng sẵn trên Android 11+, sếp thử nhắn tin khi app ở nền nếu muốn biết sớm).

## Điểm hook (dự kiến, `TMessagesProj/src/main/java/org/telegram/`, bản 13.2.2)
| # | Mục đích | Vị trí |
|---|---|---|
| 1 | Tin mới realtime | `messenger/MessagesController.java:18474` `processUpdateArray` (nhánh `TL_updateNewMessage` `:18562`); `messenger/NotificationsController.java:1085` `processNewMessages` (gọi từ MessagesController `:16820,17091,17730,18120,19855,20188`). Cờ mentioned gán `MessagesController.java:18061`. |
| 2 | Reaction | `MessagesController.java:19658` (`TL_updateMessageReactions`); unread reactions `:21477-21536`; `MessagesStorage.java:18769` `updateUnreadReactionsCountInternal` |
| 3 | Gắn BubbleMetadata / thông báo | `NotificationsController.java:3668-3729`, `showOrUpdateNotification :4172`, `showExtraNotifications :4897` |
| 4 | Đã đọc mention/reaction | `MessagesController.java:14697` `markMentionsAsRead`, `:21669` `markReactionsAsRead`, `:14436-14440` `markMessageContentAsRead` |
| 5 | Đọc cờ mentioned / đếm | `NotificationsController.java:541,560,1257,1618,1693,4263`; `MessagesController.java:9844,13951,14233`; `MessagesStorage.java:1035,2488,15359,17194` |
| 6 | Tin được reply | `messenger/MessageObject.java:210` `replyMessageObject`, gán `:2078/:2083`; `reply_to_msg_id` `:527,535`. Người gửi ở `replyMessageObject.messageOwner` (from_id: chưa xác nhận, kiểm khi code Phase 2). |
| 7 | Cài đặt → Thông báo | `ui/NotificationsSettingsActivity.java`: row khai báo `:101-159`, gán `:172-200` (chèn sau `reactionsRow :186`), `createView :480` |

## Nạp chuỗi dịch
- Thứ tự `LocaleController.getString` → `getStringV2` (`:4783`): langpack server (nếu `BuildVars.USE_CLOUD_STRINGS=true`, đang true) → resource `strings.xml` qua res id. Cùng key thì server thắng.
- Cách thêm chuỗi Monika ít diff nhất: **file mới `res/values/strings_monika.xml`** (tên key tiền tố `Monika*` để không trùng; không sửa file gốc, không cần hook; AAPT tự gộp). Chưa build thử.
- Không có `res/values-vi` trong repo: tiếng Việt chỉ đến từ langpack server. Chuỗi Monika cần tiếng Việt thì thêm `res/values-vi/strings_monika.xml` (cần test Android chọn đúng) hoặc mặc định tiếng Việt trong `values/`. **Quyết định cho Phase 1**, chưa chốt.

## H1 — cách test (2 phút, bằng Telegram chính thức)
1. Nhóm có A và B. B gửi tin X. A nhắn **reply** vào X (không @tag).
2. Ở máy B: ngoài danh sách chat, nhóm có hiện badge "@" (mention chưa đọc) không? Mở menu nhóm → có mục "Tin nhắn được nhắc" không?
3. Kết quả: có = H1 đúng (backfill reply đi cùng mention); không = cần thêm lượt gọi cho reply.
