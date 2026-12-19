package com.balloonstat.voicememo

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ListView
import android.widget.TextView

/**
 * 録音して端末内に保存し、一覧表示・再生・削除できる画面。
 * 第2段階で、各録音を共有画面経由で Muse アプリなどに送れるようにした。
 * 第4段階で、Muse の返信テキストを共有で受け取り、録音に紐付けて表示できるようにした。
 */
class MainActivity : Activity() {

    private lateinit var store: RecordingStore
    private val recorder = AudioRecorder()
    private lateinit var player: AudioPlayer
    private lateinit var adapter: RecordingAdapter

    private lateinit var recordButton: Button
    private lateinit var statusText: TextView
    private lateinit var emptyText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        store = RecordingStore(this)
        player = AudioPlayer { refreshPlayingState() }

        recordButton = findViewById(R.id.recordButton)
        statusText = findViewById(R.id.statusText)
        emptyText = findViewById(R.id.emptyText)

        adapter = RecordingAdapter(
            context = this,
            onPlayToggle = { item -> togglePlay(item) },
            onShare = { item -> shareRecording(item) },
            onDelete = { item -> confirmDelete(item) },
        )
        val listView = findViewById<ListView>(R.id.recordingList)
        listView.adapter = adapter
        listView.setOnItemClickListener { _, _, position, _ ->
            adapter.getItem(position)?.let { showNote(it) }
        }

        recordButton.setOnClickListener {
            if (recorder.isRecording) stopRecording() else startRecordingIfPermitted()
        }

        refreshList()
        handleSharedText(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleSharedText(intent)
    }

    override fun onDestroy() {
        recorder.cancel()
        player.stop()
        super.onDestroy()
    }

    // ---- 録音 ----

    private fun startRecordingIfPermitted() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_RECORD_AUDIO)
            return
        }
        startRecording()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_RECORD_AUDIO) return
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            startRecording()
        } else {
            statusText.setText(R.string.status_permission_denied)
        }
    }

    private fun startRecording() {
        player.stop()
        refreshPlayingState()
        recorder.start(store.newRecordingFile())
        recordButton.setText(R.string.record_stop)
        statusText.setText(R.string.status_recording)
    }

    private fun stopRecording() {
        val saved = recorder.stop()
        recordButton.setText(R.string.record_start)
        statusText.setText(
            if (saved != null) R.string.status_saved else R.string.status_ready
        )
        refreshList()
    }

    // ---- 再生・送信・削除 ----

    private fun togglePlay(item: RecordingItem) {
        if (player.playingFile == item.file) {
            player.stop()
        } else {
            player.play(item.file)
        }
        refreshPlayingState()
    }

    private fun shareRecording(item: RecordingItem) {
        // 返ってきた結果を紐付けるため、最後に送った録音を覚えておく。
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_SHARED, item.file.name)
            .apply()
        if (!RecordingSharer.share(this, item)) {
            statusText.setText(R.string.status_share_failed)
        }
    }

    // ---- 結果テキストの受け取り・表示（第4段階） ----

    /** 共有で受け取ったテキストを、最後に送った録音（無ければ最新の録音）に紐付けて保存する。 */
    private fun handleSharedText(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        if (intent.type != "text/plain") return
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
        if (text.isNullOrEmpty()) return

        val lastSharedName = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            .getString(KEY_LAST_SHARED, null)
        val target = lastSharedName?.let { store.findByName(it) }
            ?: store.list().firstOrNull()
        if (target == null) {
            statusText.setText(R.string.status_note_no_recording)
            return
        }
        store.saveNote(target, text)
        refreshList()
        statusText.text = getString(R.string.status_note_saved) + "（" + target.file.name + "）"
    }

    private fun showNote(item: RecordingItem) {
        AlertDialog.Builder(this)
            .setTitle(R.string.note_dialog_title)
            .setMessage(item.note ?: getString(R.string.note_empty))
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun confirmDelete(item: RecordingItem) {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_confirm_title)
            .setMessage(item.file.name)
            .setPositiveButton(R.string.delete) { _, _ ->
                if (player.playingFile == item.file) player.stop()
                store.delete(item)
                refreshList()
                refreshPlayingState()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    // ---- 一覧 ----

    private fun refreshList() {
        val items = store.list()
        adapter.clear()
        adapter.addAll(items)
        adapter.notifyDataSetChanged()
        emptyText.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun refreshPlayingState() {
        adapter.playingFile = player.playingFile
        adapter.notifyDataSetChanged()
    }

    private companion object {
        const val REQUEST_RECORD_AUDIO = 1
        const val PREFS_NAME = "voice_memo"
        const val KEY_LAST_SHARED = "last_shared_recording"
    }
}
