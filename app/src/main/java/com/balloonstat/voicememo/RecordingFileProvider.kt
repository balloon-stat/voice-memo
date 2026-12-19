package com.balloonstat.voicememo

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File
import java.io.FileNotFoundException

/**
 * アプリ専用ストレージ内の録音ファイルを、共有先アプリに一時的に読ませるための窓口。
 *
 * AndroidX の FileProvider と同じ役割を、依存ライブラリなしで実装したもの。
 * URI は content://com.balloonstat.voicememo.fileprovider/recordings/<ファイル名> の形。
 * プロバイダ自体は非公開（exported=false）で、共有時に付けた一時許可
 * （FLAG_GRANT_READ_URI_PERMISSION）を持つアプリだけが読める。
 */
class RecordingFileProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun getType(uri: Uri): String = MIME_TYPE

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val file = resolve(uri)
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val file = resolve(uri)
        val columns = projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        val cursor = MatrixCursor(columns)
        val row = columns.map { column ->
            when (column) {
                OpenableColumns.DISPLAY_NAME -> file.name
                OpenableColumns.SIZE -> file.length()
                else -> null
            }
        }
        cursor.addRow(row)
        return cursor
    }

    // 読み取り専用。書き込み系は使わない。
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    /** URI から録音ファイルを特定する。recordings フォルダの外は指せないようにする。 */
    private fun resolve(uri: Uri): File {
        val ctx = context ?: throw FileNotFoundException("context がありません")
        val segments = uri.pathSegments
        if (segments.size != 2 || segments[0] != "recordings") {
            throw FileNotFoundException("不明なURIです: $uri")
        }
        val name = segments[1]
        if (name.contains("/") || name.contains("..") || !name.endsWith(".m4a")) {
            throw FileNotFoundException("不明なファイル名です: $name")
        }
        val file = File(File(ctx.filesDir, "recordings"), name)
        if (!file.isFile) throw FileNotFoundException("ファイルがありません: $name")
        return file
    }

    companion object {
        const val AUTHORITY = "com.balloonstat.voicememo.fileprovider"
        const val MIME_TYPE = "audio/mp4"

        /** 録音ファイルに対応する content URI を作る。 */
        fun uriFor(file: File): Uri =
            Uri.Builder()
                .scheme("content")
                .authority(AUTHORITY)
                .appendPath("recordings")
                .appendPath(file.name)
                .build()
    }
}
