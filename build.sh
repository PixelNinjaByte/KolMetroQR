#!/bin/sh
# Needs: aapt2 (aapt pkg), dalvik-exchange, zipalign, apksigner, android-sdk-platform-23, JDK, zip
# Usage: ./build.sh                              (test build, throwaway key)
#        KEYSTORE=path KS_PASS=pass ./build.sh  (release build)
set -e
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf out && mkdir -p out/classes
aapt2 compile --dir res -o out/res.zip
aapt2 link -I $JAR --manifest AndroidManifest.xml -A assets \
  --min-sdk-version 24 --target-sdk-version 34 -o out/base.apk out/res.zip
javac -nowarn -source 8 -target 8 -bootclasspath $JAR -d out/classes $(find src -name '*.java')
dalvik-exchange --dex --min-sdk-version=24 --output=out/classes.dex out/classes
(cd out && zip -qj base.apk classes.dex)
zipalign -f 4 out/base.apk out/aligned.apk
if [ -z "$KEYSTORE" ]; then
  KEYSTORE=out/test.jks KS_PASS=testpass
  keytool -genkeypair -keystore $KEYSTORE -storepass $KS_PASS -keypass $KS_PASS \
    -alias test -keyalg RSA -keysize 2048 -validity 30 -dname "CN=Test build"
fi
apksigner sign --ks "$KEYSTORE" --ks-pass "pass:$KS_PASS" --out out/KolMetroQR.apk out/aligned.apk
