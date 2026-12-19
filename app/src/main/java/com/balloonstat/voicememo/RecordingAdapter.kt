package com.balloonstat.voicememo

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.TextView
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 録音一覧の表示。各行に再生／停止、送る、削除のボタンを持つ。 */
class RecordingAdapter(
    context: Context,
    private val onPlayToggle: (RecordingItem) -> Unit,
    private val onShare: (RecordingItem) -> Unit,
    private val onDelete: (RecordingItem) -> Unit,
) : ArrayAdapter<RecordingItem>(context, 0) {

    /** 現在再生中のファイル。その行のボタンだけ「停止」表示になる。 */
    var playingFile: File? = null

    private val dateFormat = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.JAPAN)

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.item_recording, parent, false)
        val item = getItem(position) ?: return view

        view.findViewById<TextView>(R.id.itemTitle).text =
            dateFormat.format(Date(item.recordedAtMillis))
        view.findViewById<TextView>(R.id.itemSubtitle).text =
            "${item.file.name} / ${formatSize(item.sizeBytes)}"

        val noteText = view.findViewById<TextView>(R.id.itemNote)
        if (item.note != null) {
            noteText.text = item.note
            noteText.visibility = View.VISIBLE
        } else {
            noteText.visibility = View.GONE
        }

        val playButton = view.findViewById<Button>(R.id.playButton)
        playButton.text = context.getString(
            if (item.file == playingFile) R.string.stop else R.string.play
        )
        playButton.setOnClickListener { onPlayToggle(item) }
        view.findViewById<Button>(R.id.shareButton)
            .setOnClickListener { onShare(item) }
        view.findViewById<Button>(R.id.deleteButton)
            .setOnClickListener { onDelete(item) }
        return view
    }

    private fun formatSize(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> String.format(Locale.JAPAN, "%.1f MB", bytes / (1024.0 * 1024.0))
    }
}
