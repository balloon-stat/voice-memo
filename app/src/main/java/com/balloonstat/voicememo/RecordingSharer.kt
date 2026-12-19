package com.balloonstat.voicememo

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent

/**
 * 第2段階: 録音ファイルを Android の共有画面経由で他アプリ（Museアプリなど）に送る。
 *
 * 共有先で Muse アプリを選ぶと、録音ファイルがチャットに添付される想定。
 * あわせて、文字起こしと要約をお願いする文面も付ける。
 */
object RecordingSharer {

    /** 共有画面を開く。共有先が無い場合は false を返す。 */
    fun share(activity: Activity, item: RecordingItem): Boolean {
        val uri = RecordingFileProvider.uriFor(item.file)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = RecordingFileProvider.MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, item.file.name)
            putExtra(Intent.EXTRA_TEXT, activity.getString(R.string.share_text))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(
            sendIntent,
            activity.getString(R.string.share_chooser_title),
        )
        return try {
            activity.startActivity(chooser)
            true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }
}
