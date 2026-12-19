package com.balloonstat.voicememo

import android.media.MediaRecorder
import android.os.Build
import java.io.File

/** MediaRecorder による録音（m4a / AAC）。 */
class AudioRecorder {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null

    val isRecording: Boolean get() = recorder != null

    fun start(file: File) {
        check(recorder == null) { "already recording" }
        val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder()
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        r.setAudioSource(MediaRecorder.AudioSource.MIC)
        r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        r.setAudioEncodingBitRate(128_000)
        r.setAudioSamplingRate(44_100)
        r.setOutputFile(file.absolutePath)
        r.prepare()
        r.start()
        recorder = r
        outputFile = file
    }

    /**
     * 録音を止めて保存先ファイルを返す。
     * 短すぎて保存に失敗した場合はファイルを消して null を返す。
     */
    fun stop(): File? {
        val r = recorder ?: return null
        val file = outputFile
        recorder = null
        outputFile = null
        return try {
            r.stop()
            r.release()
            file
        } catch (e: RuntimeException) {
            r.release()
            file?.delete()
            null
        }
    }

    /** 録音を破棄する（画面終了時など）。 */
    fun cancel() {
        val r = recorder ?: return
        recorder = null
        try {
            r.stop()
        } catch (_: RuntimeException) {
        }
        r.release()
        outputFile?.delete()
        outputFile = null
    }
}
