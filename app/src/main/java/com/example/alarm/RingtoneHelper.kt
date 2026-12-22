package com.example.alarm

import android.content.Context
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri

data class RingtoneOption(
    val title: String,
    val uriString: String
)

object RingtoneHelper {
    private var previewRingtone: Ringtone? = null

    fun loadAlarmRingtones(context: Context, defaultLabel: String): List<RingtoneOption> {
        val options = mutableListOf(
            RingtoneOption(title = defaultLabel, uriString = "")
        )
        runCatching {
            val manager = RingtoneManager(context).apply {
                setType(RingtoneManager.TYPE_ALARM)
            }
            val cursor = manager.cursor
            cursor?.use {
                val seen = mutableSetOf<String>()
                var count = 0
                while (it.moveToNext() && count < 25) {
                    val title = it.getString(RingtoneManager.TITLE_COLUMN_INDEX).orEmpty()
                    val uri = manager.getRingtoneUri(it.position)?.toString().orEmpty()
                    if (uri.isNotBlank() && seen.add(uri)) {
                        options.add(RingtoneOption(title = title.ifBlank { defaultLabel }, uriString = uri))
                        count++
                    }
                }
            }
        }
        return options
    }

    fun playPreview(context: Context, uriString: String) {
        stopPreview()
        runCatching {
            val uri = if (uriString.isNotBlank()) {
                Uri.parse(uriString)
            } else {
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            }
            if (uri != null) {
                previewRingtone = RingtoneManager.getRingtone(context, uri)?.also { it.play() }
            }
        }
    }

    fun stopPreview() {
        runCatching { previewRingtone?.stop() }
        previewRingtone = null
    }
}
