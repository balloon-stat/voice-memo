# voice memo

Androidで音声メモを録音し、Museに文字起こしと要約を依頼できる試作アプリです。
録音から結果の保存まで、Android標準の共有機能を使って手動で受け渡しします。

## できること

- 音声を録音して、端末内に保存する（m4a / AAC形式）
- 保存した録音を新しい順に一覧表示し、再生・削除する
- 録音を共有画面からMuseアプリなどへ送る
  - 「音声メモです。文字起こしと要約をお願いします。」という文面が付きます
- Museの返信テキストを共有して「voice memo」を選ぶと、結果として保存する
  - 結果は対象の録音の下に表示され、行をタップすると全文が見られます
  - 録音を削除すると、紐付いた結果も一緒に削除されます

結果の受け渡しは自動化されていません。録音を送る操作と、返信を共有して
戻す操作の、2回の手動共有が必要です。

## 使い方

1. 「録音開始」を押して録音し、「録音停止」で保存します。
   初回はマイクの許可を求められます。
2. 一覧で対象の録音の「送る」を押し、共有先でMuseアプリを選びます。
3. Museから文字起こしと要約の返信を受け取ります。
4. 返信テキストを共有し、共有先で「voice memo」を選びます。
   結果が、最後に送った録音に紐付いて保存されます。

## 対応環境

- Android 8.0（API 26）以上
- マイク

録音と結果は、アプリ専用ストレージ（`files/recordings/` と
`files/notes/`）に保存されます。他のアプリからは見えません。
アプリ自体はネットワーク通信を行いません。録音を外部へ送るのは、
利用者が共有画面で送信先を選んだときだけです。

## ビルド

Kotlin製で、外部ライブラリには依存していません。画面はXMLレイアウトと
Android標準の部品で作っています。

必要なもの:

- JDK 17
- Android SDK platform 34 / build-tools 34.0.0
- Kotlin 1.9.24

### Android Studio / Gradle

Gradle用の設定ファイル（`settings.gradle.kts`、`build.gradle.kts`、
`app/build.gradle.kts`）を含んでいます。Android Studioでプロジェクトを
開いてビルドできます。Gradle Wrapperは含んでいないため、コマンドラインで
ビルドする場合は、手元のGradleを使ってください。

### build.sh

Gradleを使わず、KotlinコンパイラとAndroid SDKの道具（aapt2 / d8 /
zipalign / apksigner）で直接APKを組み立てるスクリプトも含んでいます。

```sh
./build.sh
```

道具の置き場所は環境変数で指定できます。

- `TOOLS`: 道具を置いたフォルダ（既定は `~/workspace/tools`）。
  その下に `jdk/`、`android-sdk/`、`kotlinc/` がある想定です。
- `JAVA_HOME`: JDKの場所（既定は `$TOOLS/jdk`）
- `ANDROID_HOME`: Android SDKの場所（既定は `$TOOLS/android-sdk`）

生成されるAPKは `voice-memo-step4.apk` です。署名用の鍵
（`debug.keystore`）がなければ自動で作成します。同じ鍵で署名したAPKは
上書きインストールでき、保存済みの録音も残ります。鍵が変わると
上書きインストールできないため、使い続ける場合は鍵を保管してください。

## ファイル構成

```
voice-memo-android/
├── README.md
├── LICENSE                   MITライセンス
├── PLAN.md                   開発の段階と現在の状態
├── build.sh                  Gradleを使わないビルド用スクリプト
├── settings.gradle.kts       Gradle設定
├── build.gradle.kts
├── gradle.properties
└── app/
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/balloonstat/voicememo/
        │   ├── MainActivity.kt          画面と操作
        │   ├── AudioRecorder.kt         録音（MediaRecorder）
        │   ├── AudioPlayer.kt           再生（MediaPlayer）
        │   ├── RecordingStore.kt        保存先と一覧・削除
        │   ├── RecordingItem.kt         録音1件分のデータ
        │   ├── RecordingAdapter.kt      一覧の表示
        │   ├── RecordingSharer.kt       共有画面を開く
        │   ├── RecordingFileProvider.kt 録音を共有先に一時的に読ませる
        │   └── RecordingNoteStore.kt    結果テキストの保存
        └── res/
            ├── layout/activity_main.xml   画面のレイアウト
            ├── layout/item_recording.xml  一覧1行のレイアウト
            └── values/strings.xml, themes.xml
```

`RecordingFileProvider` は、AndroidXのFileProviderに相当する仕組みを
依存ライブラリなしで実装したものです。アプリ専用ストレージ内の録音を、
共有先アプリに一時的に読ませるために使います。

## 状態

試作として一区切りし、休止中です。録音から送信、文字起こし・要約、
結果の保存までの一巡は実機で確認済みです。今後の候補は
[PLAN.md](PLAN.md) に記録しています。

## ライセンス

[MITライセンス](LICENSE)です。
