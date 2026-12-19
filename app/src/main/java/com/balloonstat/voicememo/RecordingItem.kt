package com.balloonstat.voicememo

import java.io.File

/** 保存済みの録音1件分。 */
data class RecordingItem(
    val file: File,
    val recordedAtMillis: Long,
    val sizeBytes: Long,
    /** Muse から返ってきた文字起こし・要約。まだ無ければ null。 */
    val note: String? = null,
)
