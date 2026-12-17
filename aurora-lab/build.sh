#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:?Android SDK not configured}}"
bt="$sdk/build-tools/35.0.0"
jar="$sdk/platforms/android-35/android.jar"
out="$PWD/build"
rm -rf "$out"
mkdir -p "$out/gen" "$out/classes" "$out/dex" "$out/dist" "$out/tests"
javac --release 8 -encoding UTF-8 -d "$out/tests" \
  src/com/rodrigosalesf/auroralab/SafeAreaMath.java tests/com/rodrigosalesf/auroralab/SafeAreaTest.java
java -cp "$out/tests" com.rodrigosalesf.auroralab.SafeAreaTest | tee "$out/dist/safe-area-tests.txt"
"$bt/aapt2" compile --dir res -o "$out/res.zip"
"$bt/aapt2" link -I "$jar" --manifest AndroidManifest.xml --java "$out/gen" -o "$out/resources.apk" "$out/res.zip"
find src "$out/gen" -name '*.java' -print > "$out/sources.txt"
javac --release 8 -encoding UTF-8 -cp "$jar" -d "$out/classes" @"$out/sources.txt"
jar cf "$out/classes.jar" -C "$out/classes" .
"$bt/d8" --release --min-api 29 --lib "$jar" --output "$out/dex" "$out/classes.jar"
cp "$out/resources.apk" "$out/unaligned.apk"
(cd "$out/dex" && zip -q -u "$out/unaligned.apk" classes*.dex)
"$bt/zipalign" -f 4 "$out/unaligned.apk" "$out/aligned.apk"
# Per-build disposable development key; never shared or installed as a system certificate.
# Each clean build has a different signer; future lab versions may need reinstall.
keydir="$(mktemp -d)"
trap 'rm -rf "$keydir"' EXIT
keytool -genkeypair -noprompt -keyalg RSA -keysize 2048 -validity 3650 \
  -keystore "$keydir/lab.jks" -storepass android -keypass android -alias lab \
  -dname "CN=Aurora Glass Lab Development,O=Local Experiment,C=BR"
"$bt/apksigner" sign --ks "$keydir/lab.jks" --ks-pass pass:android --key-pass pass:android \
  --out "$out/dist/Aurora-Glass-Lab-0.2.0.apk" "$out/aligned.apk"
"$bt/apksigner" verify --verbose --print-certs "$out/dist/Aurora-Glass-Lab-0.2.0.apk" | tee "$out/dist/signature.txt"
"$bt/aapt2" dump badging "$out/dist/Aurora-Glass-Lab-0.2.0.apk" | tee "$out/dist/package.txt"
"$bt/zipalign" -c 4 "$out/dist/Aurora-Glass-Lab-0.2.0.apk"
(cd "$out/dist" && sha256sum Aurora-Glass-Lab-0.2.0.apk > SHA256SUMS.txt)
