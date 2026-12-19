package com.balloonstat.voicememo

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 録音ファイルの保存場所と一覧・削除を担当する。
 * 保存先はアプリ専用ストレージ（filesDir/recordings）で、他アプリからは見えない。
 */
class RecordingStore(context: Context) {

    private val dir: File = File(context.filesDir, "recordings").apply { mkdirs() }
    private val noteStore = RecordingNoteStore(context)

    /** 新しい録音の保存先ファイルを作る。ファイル名は日時ベース。 */
    fun newRecordingFile(nowMillis: Long = System.currentTimeMillis()): File {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.JAPAN).format(Date(nowMillis))
        var file = File(dir, "memo-$stamp.m4a")
        var suffix = 1
        while (file.exists()) {
            file = File(dir, "memo-$stamp-$suffix.m4a")
            suffix++
        }
        return file
    }

    /** 保存済み録音を新しい順に返す。 */
    fun list(): List<RecordingItem> {
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".m4a") } ?: return emptyList()
        return files
            .sortedByDescending { it.lastModified() }
            .map { RecordingItem(it, it.lastModified(), it.length(), noteStore.load(it)) }
    }

    /** ファイル名から録音を探す。結果テキストの紐付けに使う。 */
    fun findByName(name: String): RecordingItem? =
        list().firstOrNull { it.file.name == name }

    /** 結果テキストを録音に紐付けて保存する。 */
    fun saveNote(item: RecordingItem, text: String) = noteStore.save(item.file, text)

    fun delete(item: RecordingItem): Boolean {
        noteStore.delete(item.file)
        return item.file.delete()
    }
}
