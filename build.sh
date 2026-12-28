#!/bin/bash
# Builds without Google's SDK, using Ubuntu packages:
# aapt apksigner zipalign dalvik-exchange android-sdk-platform-23
set -euo pipefail
cd "$(dirname "$0")"
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
SRC=app/src/main; O=out; rm -rf $O; mkdir -p $O/gen $O/cls $O/stub $O/test
sed 's|<manifest |<manifest package="dev.local.sidekeymark" |' $SRC/AndroidManifest.xml > $O/AndroidManifest.xml
aapt package -f -0 arsc -M $O/AndroidManifest.xml -S $SRC/res -A $SRC/assets -I $JAR -J $O/gen -F $O/raw.apk \
  --min-sdk-version 28 --target-sdk-version 34 --version-code 3 --version-name 0.3
javac -nowarn -source 8 -target 8 -bootclasspath $JAR -d $O/stub $(find stubs -name '*.java')
javac -nowarn -source 8 -target 8 -bootclasspath $JAR -cp $O/stub -d $O/cls $(find $SRC/java $O/gen -name '*.java')
javac -cp $O/cls -d $O/test test/LogicTest.java
java -cp $O/cls:$O/test dev.local.sidekeymark.LogicTest
dalvik-exchange --dex --min-sdk-version=26 --output=$O/classes.dex $O/cls
(cd $O && zip -q raw.apk classes.dex)
zipalign -f 4 $O/raw.apk $O/aligned.apk
[ -f test-signing.jks ] || keytool -genkeypair -keystore test-signing.jks -storepass android -keypass android \
  -alias test -keyalg RSA -keysize 2048 -validity 10000 -dname CN=SideKeyMarkTest
apksigner sign --ks test-signing.jks --ks-pass pass:android --min-sdk-version 24 --out $O/SideKeyMark.apk $O/aligned.apk
apksigner verify --min-sdk-version 28 -v $O/SideKeyMark.apk
