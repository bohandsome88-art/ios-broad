#!/usr/bin/env bash
set -euo pipefail
: "${KEYSTORE_PASSWORD:?Set KEYSTORE_PASSWORD to the signing.p12 password}"
cd -- "$(dirname -- "$0")"
mkdir -p build
KOTLIN_CP='tools/*'
java -Xmx384m -cp "$KOTLIN_CP" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler \
  -no-stdlib -no-reflect -classpath tools/kotlin-stdlib.jar \
  -d build/check.jar src/Telex.kt src/EditorRules.kt src/KeyFeedback.kt src/KeyGeometry.kt src/EmojiCatalog.kt tests/*.kt
java -cp build/check.jar:tools/kotlin-stdlib.jar vn.banphim.nhe.TelexCheckKt
java -cp build/check.jar:tools/kotlin-stdlib.jar vn.banphim.nhe.KeyFeedbackCheckKt
java -cp build/check.jar:tools/kotlin-stdlib.jar vn.banphim.nhe.KeyGeometryCheckKt
python3 tests/check_space_touch.py
java -cp build/check.jar:tools/kotlin-stdlib.jar vn.banphim.nhe.EmojiCheckKt
python3 generate_resources.py
python3 tests/check_emoji_routes.py
python3 tests/check_emoji_height.py
mkdir -p build/generated build/classes build/dex
# Clear only generated build files so stale classes cannot enter the APK.
python3 - <<'PY'
from pathlib import Path
import shutil
root = (Path.cwd() / 'build').resolve()
for name in ('generated', 'classes', 'dex'):
    target = (root / name).resolve()
    assert target.parent == root and target.name in ('generated', 'classes', 'dex')
    shutil.rmtree(target)
    target.mkdir()
PY
aapt package -f -m -M AndroidManifest.xml -S res -I tools/android.jar -J build/generated -F build/resources.apk
javac -source 8 -target 8 -classpath tools/android.jar -d build/classes build/generated/vn/banphim/nhe/R.java
java -Xmx384m -cp "$KOTLIN_CP" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler \
  -no-stdlib -no-reflect -jvm-target 1.8 \
  -classpath tools/android.jar:tools/kotlin-stdlib.jar:build/classes \
  -d build/classes src/*.kt
jar cf build/app.jar -C build/classes .
java -Xmx384m -cp tools/r8.jar com.android.tools.r8.D8 --release --min-api 23 \
  --lib tools/android.jar --output build/dex build/app.jar tools/kotlin-stdlib.jar tools/annotations.jar
python3 - <<'PY'
from pathlib import Path
from zipfile import ZipFile, ZIP_STORED, ZIP_DEFLATED
with ZipFile('build/resources.apk') as src, ZipFile('build/unsigned.apk', 'w') as out:
    for item in src.infolist():
        out.writestr(item.filename, src.read(item.filename), compress_type=ZIP_STORED if item.filename == 'resources.arsc' else ZIP_DEFLATED)
    for dex in sorted(Path('build/dex').glob('*.dex')):
        out.write(dex, dex.name, compress_type=ZIP_DEFLATED)
PY
# Keep the original certificate for upgrades; never ship the keystore.
if [ ! -f signing.p12 ]; then
  keytool -genkeypair -keystore signing.p12 -storetype PKCS12 -storepass:env KEYSTORE_PASSWORD \
    -keypass:env KEYSTORE_PASSWORD -alias keyboard -keyalg RSA -keysize 2048 -validity 10000 \
    -dname 'CN=Ban phim Nhe local development'
fi
apksigner sign --ks signing.p12 --ks-pass env:KEYSTORE_PASSWORD --key-pass env:KEYSTORE_PASSWORD \
  --out build/ios-broad-1.1.8.apk build/unsigned.apk
apksigner verify --verbose build/ios-broad-1.1.8.apk
aapt dump badging build/ios-broad-1.1.8.apk
