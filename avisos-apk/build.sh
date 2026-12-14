#!/bin/bash
# Compila el APK sin Gradle. Uso: ./build.sh /ruta/al/sdk
set -e
SDK=${1:-$ANDROID_HOME}; BT=$SDK/build-tools/34.0.0; AJ=$SDK/platforms/android-34/android.jar
rm -rf out && mkdir -p out/classes out/dex out/res
$BT/aapt2 compile --dir res -o out/res
$BT/aapt2 link -o out/base.apk --manifest AndroidManifest.xml -I $AJ -A assets --min-sdk-version 26 --target-sdk-version 34 $(find out/res -name '*.flat')
javac --release 8 -classpath $AJ -d out/classes $(find src -name '*.java')
$BT/d8 --release --lib $AJ --output out/dex $(find out/classes -name '*.class')
(cd out/dex && zip -q -j ../base.apk classes.dex)
$BT/zipalign -f -p 4 out/base.apk out/aligned.apk
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -storepass android -keypass android -alias debug -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Avisos" >/dev/null 2>&1
$BT/apksigner sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android --out avisos.apk out/aligned.apk
echo OK
