# Đổi logo splash (màn chờ lúc mở app)

- **Android 12+**: logo là `TMessagesProj/src/main/res/drawable/monika_splash.xml` (vector 288dp: vòng gradient Ocean + chữ M trắng).
  Muốn đổi logo: sửa `pathData` của chữ M (hoặc thay cả file bằng vector khác, giữ khung 288x288, phần hiển thị nằm trong vòng tròn đường kính ~192).
  Màu nền splash: `values-v31/styles.xml` (sáng: trắng), `values-night/styles.xml` (tối: #0B0F17). Thời lượng hiệu ứng thoát chỉ có tác dụng với icon động; icon Monigram là ảnh tĩnh nên giá trị `splash_screen_duration` (values/integers.xml) gần như không đổi gì.
- **Android 11 trở xuống**: hệ điều hành không hỗ trợ SplashScreen API, màn chờ chỉ là nền đơn sắc (`windowBackground` trong `values/styles.xml`, `values-night/styles.xml`).
- Icon ngoài màn hình chính (launcher) là việc khác: sinh bằng `node scripts/gen-monika-icons.js` từ `monika/logo.svg`.
- Sau khi sửa: push, chờ CI build, cài lại APK (Android cache icon splash, có thể phải gỡ app cài lại mới thấy đổi).
