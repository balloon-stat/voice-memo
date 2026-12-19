package com.balloonstat.voicememo

import android.content.Context
import java.io.File

/**
 * 第4段階: Muse から返ってきた文字起こし・要約テキストの保存を担当する。
 *
 * 録音ファイル memo-20261214-042130.m4a に対して、
 * filesDir/notes/memo-20261214-042130.txt として保存する。
 */
class RecordingNoteStore(context: Context) {

    private val dir: File = File(context.filesDir, "notes").apply { mkdirs() }

    private fun noteFile(recordingFile: File): File =
        File(dir, recordingFile.nameWithoutExtension + ".txt")

    /** 結果テキストを保存する。既にあれば上書きする。 */
    fun save(recordingFile: File, text: String) {
        noteFile(recordingFile).writeText(text.trim(), Charsets.UTF_8)
    }

    /** 保存済みの結果テキストを返す。無ければ null。 */
    fun load(recordingFile: File): String? {
        val file = noteFile(recordingFile)
        if (!file.isFile) return null
        return file.readText(Charsets.UTF_8).takeIf { it.isNotBlank() }
    }

    fun delete(recordingFile: File): Boolean = noteFile(recordingFile).delete()
}
