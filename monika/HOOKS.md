# HOOKS
Mọi hook trong code gốc phải có marker `// [MONIKA]`. Liệt kê: file, hàm, mục đích.

- strings.xml L3-4: AppName/AppNameBeta -> "Monigram" (tên hiển thị, [MONIKA])
- TMessagesProj_App/build.gradle afat abiFilters: đọc property ciAbis ([MONIKA], CI chỉ build arm64+armv7)
