#!/usr/bin/env bash
# Kiểm hook [MONIKA] khớp monika/HOOKS.md. Dùng sau mỗi lần merge bản Telegram mới.
set -u
cd "$(dirname "$0")/.."
fail=0
declare -A declared

while read -r _ path min _; do
  [ -z "${path:-}" ] && continue
  declared["$path"]=1
  if [ ! -f "$path" ]; then echo "THIẾU FILE: $path"; fail=1; continue; fi
  n=$(grep -c '\[MONIKA\]' "$path" || true)
  if [ "$n" -lt "$min" ]; then echo "THIẾU MARKER: $path có $n, cần >= $min"; fail=1; else echo "ok  $path ($n/$min)"; fi
done < <(grep -E '^@hook ' monika/HOOKS.md)

# File có marker nhưng chưa khai báo (bỏ qua code riêng của Monika, tài liệu, CI, script)
while read -r f; do
  f=${f#./}
  [ -n "${declared[$f]:-}" ] && continue
  echo "CHƯA KHAI BÁO: $f có [MONIKA] nhưng không có trong HOOKS.md"; fail=1
done < <(grep -rIl '\[MONIKA\]' . \
  --include='*.java' --include='*.kt' --include='*.xml' --include='*.gradle' --include='*.kts' \
  --include='*.properties' --include='*.cpp' --include='*.h' --include='*.c' \
  --exclude-dir=.git --exclude-dir=build --exclude-dir=.cxx --exclude-dir=monika --exclude-dir=scripts \
  | grep -v '/org/telegram/monika/')

[ "$fail" -eq 0 ] && echo "HOOKS OK" || { echo "HOOKS LỖI"; exit 1; }
