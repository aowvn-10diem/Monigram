# HOOKS

Mọi hook trong code gốc phải có marker `[MONIKA]` (comment cùng/ngay trên dòng sửa).
`scripts/check-hooks.sh` đọc các dòng `@hook` bên dưới: file phải tồn tại và có **ít nhất N** marker;
file nào có marker mà không được khai báo ở đây thì CI báo lỗi.

Cú pháp: `@hook <đường dẫn> <số marker tối thiểu>` rồi mô tả sau dấu `#`.

## Danh sách

@hook TMessagesProj/src/main/res/values/strings.xml 2        # AppName/AppNameBeta -> "Monigram"
@hook TMessagesProj_App/build.gradle 1                       # afat abiFilters đọc property ciAbis (CI chỉ build arm64+armv7)
@hook gradle.properties 1                                    # APP_PACKAGE = vn.aowvn.monikagram
@hook TMessagesProj/src/main/java/org/telegram/messenger/SharedConfig.java 1        # loadConfig: chatBubbles đọc từ prefs monika_chatBubbles (mặc định tắt)
@hook TMessagesProj/src/main/java/org/telegram/messenger/LocaleController.java 2    # constructor: chọn ngôn ngữ ban đầu (Việt / Anh theo quốc gia) qua MonikaLocale
@hook TMessagesProj/src/main/java/org/telegram/ui/SettingsActivity.java 3           # thêm mục "Monigram" (id 901) mở MonikaSettingsActivity
@hook TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java 1            # menu danh sách chat: gắn chuông Trung tâm hoạt động + khởi động backfill
@hook TMessagesProj/src/main/java/org/telegram/messenger/NotificationsController.java 1  # processNewMessages: thu tag/reply
@hook TMessagesProj/src/main/java/org/telegram/messenger/MessagesController.java 4  # reaction update; markMentionsAsRead; markReactionsAsRead; markMessageContentAsRead

## Hook dự kiến cho các Phase sau

Xem mục "Điểm hook" trong `SPIKE.md`. Thêm dòng `@hook` khi hook được chèn thật.
Chuỗi dịch Monika: file mới `res/values/strings_monika.xml` (không cần hook).
