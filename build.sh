#!/usr/bin/env bash
# 音声メモAPKのビルド（現在は第4段階）。
#
# このVMでは Java のTCP接続が遮断されていて Gradle が依存関係を取得できないため、
# Kotlinコンパイラと Android SDK の道具（aapt2 / d8 / zipalign / apksigner）で
# 直接APKを組み立てる。道具は ~/workspace/tools 以下に置いたものを使う。
# Gradle用の設定ファイル（*.gradle.kts）も残してあるので、通常の環境では
# Android Studio や ./gradlew assembleDebug でもビルドできる想定。
set -euo pipefail
cd "$(dirname "$0")"

TOOLS="${TOOLS:-$HOME/workspace/tools}"
export JAVA_HOME="${JAVA_HOME:-$TOOLS/jdk}"
export PATH="$JAVA_HOME/bin:$PATH"
ANDROID_HOME="${ANDROID_HOME:-$TOOLS/android-sdk}"
PLATFORM="$ANDROID_HOME/platforms/android-34"
BUILD_TOOLS="$ANDROID_HOME/build-tools/34.0.0"
KOTLINC="$TOOLS/kotlinc/bin/kotlinc"
KOTLIN_STDLIB="$TOOLS/kotlinc/lib/kotlin-stdlib.jar"

WORK=build/manual
rm -rf "$WORK"
mkdir -p "$WORK/res-compiled" "$WORK/gen" "$WORK/classes" "$WORK/dex"

# 1. リソースのコンパイルとリンク（R.java と resources.apk を生成）
# aapt2 は manifest の package 属性を要求する（Gradleでは自動で入る）ため、
# ビルド用に package 属性を足したコピーを作る。
sed 's|<manifest |<manifest package="com.balloonstat.voicememo" |' \
    app/src/main/AndroidManifest.xml > "$WORK/AndroidManifest.xml"
"$BUILD_TOOLS/aapt2" compile --dir app/src/main/res -o "$WORK/res-compiled"
"$BUILD_TOOLS/aapt2" link \
    -I "$PLATFORM/android.jar" \
    --manifest "$WORK/AndroidManifest.xml" \
    --java "$WORK/gen" \
    --min-sdk-version 26 \
    --target-sdk-version 34 \
    --version-code 3 \
    --version-name 0.3-step4 \
    -o "$WORK/resources.apk" \
    "$WORK"/res-compiled/*.flat

# 2. R.java と Kotlin ソースのコンパイル
"$JAVA_HOME/bin/javac" -cp "$PLATFORM/android.jar" -d "$WORK/classes" \
    $(find "$WORK/gen" -name '*.java')
"$KOTLINC" -cp "$PLATFORM/android.jar:$WORK/classes" -d "$WORK/classes" \
    $(find app/src/main/java -name '*.kt')

# 3. dex 化（kotlin-stdlib も含める）
"$BUILD_TOOLS/d8" --lib "$PLATFORM/android.jar" --min-api 26 \
    --output "$WORK/dex" \
    $(find "$WORK/classes" -name '*.class') "$KOTLIN_STDLIB"

# 4. APK に classes.dex を入れて整列し、デバッグ鍵で署名
# 鍵（debug.keystore）はプロジェクト直下に置いて残す。鍵が変わると
# 上書きインストールできず、録音データも消えてしまうため。
cp "$WORK/resources.apk" "$WORK/unsigned.apk"
(cd "$WORK/dex" && zip -q ../unsigned.apk classes.dex)
"$BUILD_TOOLS/zipalign" -f 4 "$WORK/unsigned.apk" "$WORK/aligned.apk"

KEYSTORE="$(pwd)/debug.keystore"
if [ ! -f "$KEYSTORE" ]; then
    "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$KEYSTORE" \
        -storepass android -keypass android -alias androiddebugkey \
        -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
fi
"$BUILD_TOOLS/apksigner" sign --ks "$KEYSTORE" \
    --ks-pass pass:android --key-pass pass:android \
    --out voice-memo-step4.apk "$WORK/aligned.apk"

echo "APK: $(pwd)/voice-memo-step4.apk"
