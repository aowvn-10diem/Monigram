# HOOKS

Mọi hook trong code gốc phải có marker `[MONIKA]` (comment cùng/ngay trên dòng sửa).
`scripts/check-hooks.sh` đọc các dòng `@hook` bên dưới: file phải tồn tại và có **ít nhất N** marker;
file nào có marker mà không được khai báo ở đây thì CI báo lỗi.

Cú pháp: `@hook <đường dẫn> <số marker tối thiểu>` rồi mô tả sau dấu `#`.

## Danh sách

@hook TMessagesProj/src/main/res/values/strings.xml 627       # AppName/AppNameBeta + 27 chuỗi tiếng Anh nói về chính app (đổi Telegram -> Monigram, sinh bởi scripts/fetch-vi-langpack.py --patch-en)
@hook TMessagesProj_App/build.gradle 2                       # afat abiFilters đọc property ciAbis (CI chỉ build arm64+armv7); thêm profileinstaller cho baseline profile
@hook gradle.properties 1                                    # APP_PACKAGE = vn.aowvn.monikagram
@hook TMessagesProj/src/main/java/org/telegram/messenger/SharedConfig.java 4        # loadConfig: chatBubbles đọc từ prefs monika_chatBubbles (mặc định tắt)
@hook TMessagesProj/src/main/java/org/telegram/messenger/LocaleController.java 5    # constructor: chọn ngôn ngữ ban đầu (Việt / Anh theo quốc gia) qua MonikaLocale
@hook TMessagesProj/src/main/java/org/telegram/ui/SettingsActivity.java 3           # thêm mục "Monigram" (id 901) mở MonikaSettingsActivity
@hook TMessagesProj/src/main/java/org/telegram/messenger/NotificationsController.java 1  # processNewMessages: thu tag/reply
@hook TMessagesProj/src/main/java/org/telegram/messenger/MessagesController.java 6  # reaction update; markMentionsAsRead; markReactionsAsRead; markMessageContentAsRead

@hook TMessagesProj/src/main/java/org/telegram/ui/ActionBar/Theme.java 4         # đăng ký theme Monigram Day/Night làm mặc định + isDark/isLight theo tên
@hook TMessagesProj/src/main/res/drawable/icon_background_sa.xml 1               # nền icon gradient Ocean-Emerald
@hook TMessagesProj/src/main/res/drawable/icon_background.xml 1                   # nền adaptive icon chỉ gradient, bỏ khung trắng icon_background_clip
@hook TMessagesProj/src/main/res/drawable/icon_background_round.xml 1             # như trên cho icon tròn
@hook TMessagesProj/src/main/res/drawable/icon_plane.xml 1                       # icon themed (monochrome) = chữ M

@hook TMessagesProj/src/main/java/org/telegram/ui/IntroActivity.java 6          # màn chào: tiêu đề chữ Monigram, nền cầu gradient Ocean, theme sáng/tối Monigram, nút VI/EN
@hook TMessagesProj/src/main/java/org/telegram/ui/LoginActivity.java 3          # nút VI/EN ở bước nhập số điện thoại
@hook TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java 16       # chuông Trung tâm hoạt động (Hooks.onDialogsMenu) + thẻ Cần bạn (MonikaNeedCard) + đầu màn chỉ chữ Monigram
@hook TMessagesProj/src/main/java/org/telegram/ui/MainTabsActivity.java 27       # thanh dưới: Chat, Hoạt động, Soạn, Tìm, Menu (đổi slot, nhãn, trang Hoạt động, huy hiệu, click Soạn/Tìm, indexToPosition)
@hook TMessagesProj/src/main/java/org/telegram/ui/Components/glass/GlassTabView.java 4  # setLabel() + 2 icon tĩnh COMPOSE/SEARCH
@hook TMessagesProj/src/main/res/drawable/monika_splash.xml 1   # icon splash Android 12+ (chữ M trên vòng gradient), xem monika/SPLASH.md
@hook TMessagesProj/src/main/java/org/telegram/messenger/LiteMode.java 1   # loadPreference: mặc định ít hiệu ứng nặng (MonikaPerf)
@hook TMessagesProj/src/main/java/org/telegram/messenger/ImageLoader.java 12   # tên thư mục media hiển thị Telegram -> Monigram
@hook TMessagesProj/src/main/java/org/telegram/messenger/MediaController.java 11   # thư mục Tải về/Ảnh/Phim Telegram -> Monigram
@hook TMessagesProj/src/main/java/org/telegram/messenger/AndroidUtilities.java 1   # thư mục ảnh chụp Telegram -> Monigram
@hook TMessagesProj/src/main/java/org/telegram/messenger/ContactsController.java 3   # nhãn Telegram Profile/Call trong danh bạ hệ thống -> Monigram
@hook TMessagesProj/src/main/java/org/telegram/ui/SessionsActivity.java 1   # tên phiên hiện tại: Monigram Android
@hook TMessagesProj/src/main/java/org/telegram/ui/ThemePreviewActivity.java 1   # tiêu đề xem thử theme: Monigram Beta Chat
@hook TMessagesProj/src/main/java/org/telegram/ui/Components/ChatAttachAlertDocumentLayout.java 3   # tên thư mục Telegram trong chọn tệp -> Monigram
@hook TMessagesProj/src/main/java/org/telegram/ui/GroupCreateActivity.java 7   # dùng SEARCH_FIELD_HEIGHT_DP (hằng gốc đổi tên)
@hook TMessagesProj/src/main/java/org/telegram/ui/TopicsFragment.java 1   # dùng SEARCH_FIELD_HEIGHT_DP (hằng gốc đổi tên)

## File thêm mới (không cần marker, không xung đột khi sync)
- `org/telegram/monika/MonikaNeedCard.java`, `MonikaProgress.java`: thẻ "Cần bạn", vòng tiến độ, đếm đã xong hôm nay.
- `org/telegram/monika/MonikaLangChip.java`: nút VI/EN ở màn chào/đăng nhập.
- `assets/monika_vi.xml`: gói tiếng Việt nhúng sẵn, SINH bằng `python3 scripts/fetch-vi-langpack.py` (cache .cache/vi, không commit); MonikaLocale chép ra filesDir và dùng như ngôn ngữ local.
- `res/drawable-*/intro_tg_plane.webp`: SINH bằng `node scripts/gen-monika-intro.js` (chữ M thay cánh máy bay).
- `org/telegram/monika/MonikaTabs.java`: nhãn + hành động nút Soạn/Tìm.
- `org/telegram/monika/MonikaAvatarButton.java`: ảnh đại diện góc phải thanh trên (bấm mở Menu, nhấn giữ đổi tài khoản); chuông thông báo nằm ở thanh dưới (MonikaTabs.bindBellBadge).
- `org/telegram/monika/MonikaPerf.java`: mặc định Lite Mode ít hiệu ứng nặng. `MonikaLocale` có bản đệm nhị phân cho gói tiếng Việt và đổi Telegram→Monigram cho gói tải từ máy chủ.
- `TMessagesProj_App/src/main/baseline-prof.txt`: baseline profile viết tay (AOT trước các gói nóng khi khởi động/cuộn chat). Nếu đổi package của lớp nóng thì cập nhật file này; CI release báo lỗi nếu APK thiếu `assets/dexopt/baseline.prof`.
- `.github/workflows/build-release.yml`: build bản release (R8) arm64; chạy tay hoặc khi thông điệp commit chứa chuỗi kích hoạt trong file. Logo splash: xem `monika/SPLASH.md`.
- `scripts/fetch-vi-langpack.py`: nay đổi MỌI chữ Telegram→Monigram (trừ URL/@tên) cho cả tiếng Anh (`--patch-en`) và gói Việt.
- `org/telegram/monika/MonikaActivityFragment.java`: màn Hoạt động (chat có tin tag/reply bạn chưa đọc, dựa cờ unread_mentions_count).
- `ActionBar/MonikaThemes.java`: cầu nối đăng ký theme (cùng package vì ThemeInfo() là package-private).
- `assets/monika_day.attheme`, `assets/monika_night.attheme`: SINH bằng `python3 scripts/gen-monika-themes.py` (sửa token ở script rồi chạy lại).
- `res/mipmap-*/ic_launcher*.png`, `icon_foreground*.png`: SINH bằng `node scripts/gen-monika-icons.js`.

## Hook dự kiến cho các Phase sau

Xem mục "Điểm hook" trong `SPIKE.md`. Thêm dòng `@hook` khi hook được chèn thật.
Chuỗi dịch Monika: file mới `res/values/strings_monika.xml` (không cần hook).
