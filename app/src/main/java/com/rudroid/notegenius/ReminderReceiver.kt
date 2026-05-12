package com.rudroid.notegenius

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) return

        val title = intent.getStringExtra(EXTRA_TITLE)
            ?.ifBlank { "Note reminder" }
            ?: "Note reminder"

        val content = intent.getStringExtra(EXTRA_CONTENT)
            .orEmpty()
            .take(120)

        val noteId = intent.getIntExtra(EXTRA_NOTE_ID, 0)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(content)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context)
            .notify(noteId, notification)
    }

    companion object {
        const val CHANNEL_ID = "note_reminders"
        const val EXTRA_TITLE = "title"
        const val EXTRA_CONTENT = "content"
        const val EXTRA_NOTE_ID = "note_id"
    }
}
