#!/bin/bash
# Builds the APK without Gradle: aapt2 -> javac -> d8 -> zipalign -> apksigner.
# Needs: JAVA_HOME (JDK 17), ANDROID_SDK (platform 34, build-tools 34.0.0).
# Signing: set KEYSTORE and KS_PASS to your own key. Without them a throwaway test key
# with a random password is made inside the build folder (testing only).
set -e
export PATH=${JAVA_HOME:?set JAVA_HOME}/bin:$PATH
SDK=${ANDROID_SDK:?set ANDROID_SDK}
BT=$SDK/build-tools/34.0.0
PLAT=$SDK/platforms/android-34/android.jar
PROJ=$(cd "$(dirname "$0")" && pwd)
OUT=${OUT:-$PROJ/build}

rm -rf "$OUT"
mkdir -p "$OUT/res" "$OUT/gen" "$OUT/classes" "$OUT/dex"

"$BT/aapt2" compile --dir "$PROJ/res" -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$PLAT" \
  --manifest "$PROJ/AndroidManifest.xml" -R "$OUT/res.zip" \
  --java "$OUT/gen" --min-sdk-version 26 --target-sdk-version 34 \
  --version-code 15 --version-name 2.4 --auto-add-overlay

find "$PROJ/src" "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -encoding UTF-8 -source 11 -target 11 -nowarn -classpath "$PLAT" \
  -d "$OUT/classes" @"$OUT/sources.txt" 2>&1 | grep -v 'bootstrap class path' || true
if [ ! -f "$OUT/classes/com/abdalrhman/masareef/MainActivity.class" ]; then
  echo "COMPILE FAILED"; exit 1
fi

"$BT/d8" --lib "$PLAT" --min-api 26 --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q "$OUT/unsigned.apk" classes.dex)
"$BT/zipalign" -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

if [ -z "$KEYSTORE" ]; then
  KEYSTORE=$OUT/test.jks
  KS_PASS=$(head -c 12 /dev/urandom | od -An -tx1 | tr -d ' \n')
  keytool -genkeypair -keystore "$KEYSTORE" -alias key -keyalg RSA -keysize 2048 \
    -validity 10000 -storepass "$KS_PASS" -keypass "$KS_PASS" \
    -dname "CN=Masareef Test, O=Test"
fi
: "${KS_PASS:?set KS_PASS}"
KS_ALIAS=${KS_ALIAS:-$(keytool -list -keystore "$KEYSTORE" -storepass "$KS_PASS" 2>/dev/null | awk -F, '/PrivateKeyEntry/{print $1; exit}')}
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass env:KS_PASS --key-pass env:KS_PASS \
  ${KS_ALIAS:+--ks-key-alias "$KS_ALIAS"} --out "$OUT/masareef.apk" "$OUT/aligned.apk"
"$BT/apksigner" verify --print-certs "$OUT/masareef.apk" | head -3
ls -lh "$OUT/masareef.apk"
