#!/bin/bash
# Builds GaNgPoLiCe.apk without Gradle (aapt2 + javac + d8 + apksigner).
set -e
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/sdk/android}}"
BT="$(ls -d "$SDK"/build-tools/* | sort -V | tail -1)"
PD="$SDK/platforms/android-34"; [ -d "$PD" ] || PD="$(ls -d "$SDK"/platforms/android-[0-9][0-9] | sort -V | tail -1)"; PL="$PD/android.jar"
rm -rf out && mkdir -p out/res out/cls out/dex
"$BT/aapt2" compile --dir res -o out/res.zip
"$BT/aapt2" link -o out/base.apk -I "$PL" --manifest AndroidManifest.xml --min-sdk-version 21 --target-sdk-version 33 --version-code 1 --version-name 1.0 -R out/res.zip
javac -encoding UTF-8 --release 8 -cp "$PL" -d out/cls src/com/gang/police/*.java
"$BT/d8" --release --min-api 21 --lib "$PL" --output out/dex $(find out/cls -name '*.class')
cp out/base.apk out/app.apk
(cd out/dex && zip -q -j ../app.apk classes.dex)
(cd . && zip -q -r -D -X -9 out/app.apk assets)
"$BT/zipalign" -f 4 out/app.apk out/aligned.apk
[ -f release.jks ] || keytool -genkeypair -keystore release.jks -storepass gangpolice -keypass gangpolice -alias gang -keyalg RSA -keysize 2048 -validity 36500 -dname "CN=GaNg PoLiCe"
"$BT/apksigner" sign --ks release.jks --ks-pass pass:gangpolice --key-pass pass:gangpolice --out GaNgPoLiCe.apk out/aligned.apk
ls -l GaNgPoLiCe.apk
