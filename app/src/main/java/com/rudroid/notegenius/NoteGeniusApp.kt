package com.rudroid.notegenius

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.room.Room
import com.rudroid.notegenius.data.local.NoteGeniusDatabase
import com.rudroid.notegenius.data.remote.GeminiSummaryService
import com.rudroid.notegenius.data.repository.AuthRepository
import com.rudroid.notegenius.data.repository.NoteRepository
import com.rudroid.notegenius.data.repository.SettingsRepository

class NoteGeniusApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()

        createReminderChannel()

        val database = Room.databaseBuilder(
            applicationContext,
            NoteGeniusDatabase::class.java,
            "notegenius.db"
        ).build()

        container = AppContainer(
            authRepository = AuthRepository(
                getSharedPreferences("auth", MODE_PRIVATE)
            ),
            settingsRepository = SettingsRepository(
                getSharedPreferences("settings", MODE_PRIVATE)
            ),
            noteRepository = NoteRepository(database.noteDao()),
            aiSummaryService = GeminiSummaryService(),
            pdfExporter = PdfExporter(applicationContext),
            reminderScheduler = ReminderScheduler(applicationContext)
        )

    }

    private fun createReminderChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channel = NotificationChannel(
            ReminderReceiver.CHANNEL_ID,
            "Note reminders",
            NotificationManager.IMPORTANCE_HIGH
        )

        manager.createNotificationChannel(channel)
    }
}

data class AppContainer(
    val authRepository: AuthRepository,
    val settingsRepository: SettingsRepository,
    val noteRepository: NoteRepository,
    val aiSummaryService: GeminiSummaryService,
    val pdfExporter: PdfExporter,
    val reminderScheduler: ReminderScheduler
)

