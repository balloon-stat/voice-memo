package com.balloonstat.voicememo

import android.media.MediaPlayer
import java.io.File

/** MediaPlayer による再生。同時に1件だけ再生する。 */
class AudioPlayer(private val onFinished: () -> Unit) {

    private var player: MediaPlayer? = null
    var playingFile: File? = null
        private set

    fun play(file: File) {
        stop()
        val p = MediaPlayer()
        p.setDataSource(file.absolutePath)
        p.setOnCompletionListener {
            stop()
            onFinished()
        }
        p.prepare()
        p.start()
        player = p
        playingFile = file
    }

    fun stop() {
        player?.let {
            try {
                it.stop()
            } catch (_: IllegalStateException) {
            }
            it.release()
        }
        player = null
        playingFile = null
    }
}
