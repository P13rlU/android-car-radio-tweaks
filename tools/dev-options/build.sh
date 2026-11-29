#!/usr/bin/env bash
# Build dev-options.apk without Gradle: aapt2 + javac + d8 + apksigner. Same requirements as app/build.sh.
# KEYSTORE: signing key to use; without one, a new key.jks is created here (never commit it).
set -euo pipefail
cd "$(dirname "$0")"
SDK=${ANDROID_HOME:-$HOME/Android/Sdk}
BT=$SDK/build-tools/${BUILD_TOOLS:-36.1.0}
JAR=$SDK/platforms/android-36/android.jar
KS=${KEYSTORE:-key.jks}
[ -n "${JAVA_HOME:-}" ] && export PATH=$JAVA_HOME/bin:$PATH

rm -rf build && mkdir -p build/classes build/dex build/gen
$BT/aapt2 compile --dir res -o build/res.zip
$BT/aapt2 link -I "$JAR" --manifest AndroidManifest.xml --java build/gen -o build/base.apk \
  --min-sdk-version 26 --target-sdk-version 29 --version-code 1 --version-name 1.0 build/res.zip
javac --release 8 -cp "$JAR" -d build/classes $(find src build/gen -name '*.java')
$BT/d8 --release --min-api 26 --lib "$JAR" --output build/dex $(find build/classes -name '*.class')
cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q ../unsigned.apk classes.dex)
$BT/zipalign -f 4 build/unsigned.apk build/aligned.apk
[ -f "$KS" ] || keytool -genkeypair -keystore "$KS" -storepass velocita -keypass velocita \
  -alias velocita -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Velocita" >/dev/null 2>&1
$BT/apksigner sign --ks "$KS" --ks-pass pass:velocita --out dev-options.apk build/aligned.apk
echo "built $(pwd)/dev-options.apk"
