# AGENTS.md: Monigram Android

Hướng dẫn cho phiên OpenCode (và mọi agent) làm việc trong repo này. Trả lời và viết tài liệu bằng tiếng Việt, ngắn gọn.

## Bối cảnh

- **Monigram** là bản fork Telegram Android (`aowvn-10diem/Monigram`), do AowVN phát triển, dùng Telegram API, **không phải ứng dụng chính thức**. Chủ dự án: Bình Minh ("sếp"). Điều phối viên: Claude.
- Mục tiêu: bổ sung những thứ Telegram thiếu cho công việc, **mượt hơn** và **giữ thông báo tốt hơn** bản gốc.
- Định danh: `applicationId` `vn.aowvn.monikagram` (debug thêm hậu tố `.beta`), tên hiển thị **Monigram**, `minSdk` 6.0. Đổi chữ "Telegram" thành "Monigram" ở giao diện nhưng **giữ nguyên** link `t.me`, giấy phép GPL và ghi công.
- Code riêng của Monigram nằm ở `TMessagesProj/src/main/java/org/telegram/monika/` và các script ở `scripts/`.

## Đọc trước khi làm

1. `docs/KEY-FEATURES.md`: chuẩn 13 tính năng key K1-K13. Mọi thay đổi **phải giữ** các key; đọc cột "Quy tắc không được phá" của key mà thay đổi chạm tới. (File này đang ở PR #4, có thể chưa gộp vào nhánh bạn tách ra: đọc từ nhánh `claude/project-thread-skvpd6`.)
2. `docs/AGENT-PROTOCOL.md`: cách nhận việc, nhánh, PR, báo trạng thái qua GitHub. **Bắt buộc theo.**
3. `PLAN.md`: kế hoạch ban đầu do sếp viết, **không nằm trong repo**. Cần thì hỏi điều phối viên trong Issue. Lưu ý PLAN ghi "chỉ làm Android" là đã lỗi thời (có thêm bản PC).
4. `monika/SPIKE.md`, `monika/HOOKS.md` (quy ước hook có marker, diff tối thiểu so với upstream) và `README.md`: có ở các nhánh PR #2/#3.

## Quy ước repo

- **Diff tối thiểu so với upstream Telegram**: ưu tiên thêm code vào `org/telegram/monika/` và chèn hook ngắn có marker vào file gốc, theo `monika/HOOKS.md`. Sau khi sửa hook, chạy `scripts/check-hooks.sh`.
- Test logic Java thuần: `scripts/run-tests.sh` (không cần Android/Gradle).
- Bong bóng chat: **mặc định TẮT**, bật trong Cài đặt. Ngôn ngữ mặc định tiếng Việt, có nút đổi nhanh sang English; ở nước ngoài tự sang English.
- Không đổi `applicationId`, tên gói, hay thông tin ghi công/GPL khi Issue không yêu cầu.

## Build trên GitHub Actions

Không build thủ công ngoài CI; chi tiết workflow ở mục 7 của `docs/AGENT-PROTOCOL.md`. Tóm tắt:

- Chạy `compile-check` (Java, nhanh) **trước**; `build-debug` chạy ở mọi push lên `claude/**` nên **gom commit rồi mới push**.
- Dùng `-PciAbis=...`. **Không dùng `-Pandroid.injected.build.abi`** (APK bị gắn `testOnly`, không cài được).
- Secret CI: `MONIKA_API_ID`, `MONIKA_API_HASH`, `GOOGLE_SERVICES_JSON`. **Không bao giờ commit** secret, `google-services.json`, keystore; không dán vào comment.

## Tiết kiệm token

- **Không canh build liên tục.** Nghỉ dài rồi mới xem; khi xem chỉ đọc **đuôi log** (vài chục dòng cuối) và báo xanh/đỏ/dòng lỗi, không đọc log thô.
- **Gom thay đổi** trước khi push để mỗi push chỉ kích một lần build.
- Không đọc lại file đã đọc; không quét cả cây thư mục khi chưa cần (repo rất lớn, đọc đúng thư mục liên quan).
- **Xong đúng yêu cầu của Issue thì dừng.** Không thêm tính năng, không refactor ngoài phạm vi, không đánh bóng thêm.
- Cùng một lỗi sửa quá 2 lần chưa được: dừng, ghi rõ triệu chứng và đã thử gì vào Issue, gắn `blocked` hoặc `needs-owner`, đừng thử mò tiếp.

## Subagent

Được phép dùng subagent để tăng tốc, theo quy tắc:

- Giao cho subagent việc **đọc, quét, tìm kiếm, đọc đuôi log CI**. Phần quyết định và sửa code do phiên chính làm.
- **Mỗi subagent một nhiệm vụ rõ**, ghi phạm vi (thư mục/file) và dạng kết quả mong muốn.
- Yêu cầu kết quả **gọn** (dưới 40 dòng, chỉ sự thật đọc được, chỗ không chắc ghi "không chắc").
- Không cho hai subagent cùng sửa một file. Không cho subagent commit hoặc push.

## Việc cần sếp quyết

Gắn nhãn `needs-owner` trên Issue, kèm một câu hỏi và phương án khuyến nghị (xem `docs/AGENT-PROTOCOL.md`). Không tự quyết về: giá/gói, chữ hiển thị pháp lý, đổi hướng thiết kế, thứ cần secret hoặc tài khoản.
