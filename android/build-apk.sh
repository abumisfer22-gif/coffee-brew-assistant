#!/usr/bin/env bash
# Builds the APK with the Android SDK build tools directly (no Gradle download needed).
# Usage: CB_KEYSTORE=path.jks CB_KEYSTORE_PASS=... ./build-apk.sh
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
SDK="${ANDROID_HOME:-/opt/android-sdk}"
BT="$SDK/build-tools/34.0.0"
JAR="$SDK/platforms/android-34/android.jar"
APP="$HERE/app/src/main"
OUT="$HERE/out"; W="$OUT/work"
rm -rf "$OUT"; mkdir -p "$W/assets" "$W/gen" "$W/classes" "$W/dex"

cp "$HERE/../index.html" "$W/assets/index.html"
sed 's|<manifest |<manifest package="com.coffeebrew.assistant" |' "$APP/AndroidManifest.xml" > "$W/AndroidManifest.xml"

"$BT/aapt2" compile --dir "$APP/res" -o "$W/res.zip"
"$BT/aapt2" link -I "$JAR" --manifest "$W/AndroidManifest.xml" -A "$W/assets" \
  --min-sdk-version 26 --target-sdk-version 34 --version-code 1 --version-name 1.0 \
  --java "$W/gen" -o "$W/base.apk" "$W/res.zip"

javac -nowarn --release 8 -classpath "$JAR" -d "$W/classes" \
  $(find "$W/gen" "$APP/java" -name "*.java")
"$BT/d8" --release --min-api 26 --lib "$JAR" --output "$W/dex" $(find "$W/classes" -name '*.class')
(cd "$W/dex" && zip -q "$W/base.apk" classes.dex)

"$BT/zipalign" -f -p 4 "$W/base.apk" "$W/aligned.apk"
"$BT/apksigner" sign --ks "$CB_KEYSTORE" --ks-pass env:CB_KEYSTORE_PASS --ks-key-alias coffeebrew \
  --out "$OUT/coffee-brew.apk" "$W/aligned.apk"
"$BT/apksigner" verify "$OUT/coffee-brew.apk"
echo "APK: $OUT/coffee-brew.apk"
