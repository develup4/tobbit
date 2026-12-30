#!/bin/sh
# Android Studio 없이 빌드 (Ubuntu: apt install aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 openjdk-21-jdk)
set -e
cd "$(dirname "$0")"
SDK=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
[ -f tobbit-test.keystore ] || keytool -genkeypair -keystore tobbit-test.keystore -storepass android -keypass android -alias tobbit -keyalg RSA -keysize 2048 -validity 10950 -dname "CN=Tobbit Test"
rm -rf build; mkdir -p build/classes build/manifest
sed 's/<manifest /<manifest package="com.develup4.tobbit" android:versionCode="1" android:versionName="1.0" /; s#<uses-feature#<uses-sdk android:minSdkVersion="21" android:targetSdkVersion="34" />\n    <uses-feature#' app/src/main/AndroidManifest.xml > build/manifest/AndroidManifest.xml
javac -nowarn -Xlint:-options -encoding UTF-8 -source 8 -target 8 -bootclasspath "$SDK" -d build/classes app/src/main/java/com/develup4/tobbit/*.java
dalvik-exchange --dex --min-sdk-version=21 --output=build/classes.dex build/classes
aapt package -f -M build/manifest/AndroidManifest.xml -S app/src/main/res -A app/src/main/assets -I "$SDK" -0 ogg -0 mp3 -F build/raw.apk
(cd build && aapt add raw.apk classes.dex >/dev/null)
zipalign -f -p 4 build/raw.apk build/aligned.apk
apksigner sign --ks tobbit-test.keystore --ks-pass pass:android --ks-key-alias tobbit --min-sdk-version 21 --out build/Tobbit.apk build/aligned.apk
echo build/Tobbit.apk
