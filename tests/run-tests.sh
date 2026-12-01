#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT/apps/emulator-v2/source"
bash "$ROOT/.github/scripts/build-emulator-v2.sh"
mkdir -p test-out
javac -source 8 -target 8 -encoding UTF-8 -cp "out:stubout:lib/asm-3.2.jar" -d test-out test/com/che779/emu/IpcServerParserTest.java
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "test-out:out:stubout:lib/asm-3.2.jar" com.che779.emu.IpcServerParserTest
# Kiểm thử lớp dữ liệu 1.4.0 (mã hóa mật khẩu, chuyển đổi định dạng cũ, sao lưu, khôi phục)
javac -source 8 -target 8 -encoding UTF-8 -cp "out:stubout:lib/asm-3.2.jar" -d test-out test/org/microemu/app/DataStoreTest.java test/org/microemu/app/MigrateLinuxTest.java test/org/microemu/app/BundleTest.java
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "test-out:out:stubout:lib/asm-3.2.jar" org.microemu.app.DataStoreTest
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "test-out:out:stubout:lib/asm-3.2.jar" org.microemu.app.BundleTest
for v in v1 v2; do
  H="$(mktemp -d)"
  env -u APPDATA java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Duser.home="$H" -cp "test-out:out:stubout:lib/asm-3.2.jar" org.microemu.app.MigrateLinuxTest "$v"
  rm -rf "$H"
done
python3 "$ROOT/tests/verify_project2.py"
