package com.saimway.superlearning.worker

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.saimway.superlearning.MainActivity
import com.saimway.superlearning.R
import com.saimway.superlearning.data.model.ContractStatus
import com.saimway.superlearning.data.model.SavedAppState
import com.saimway.superlearning.domain.ParkinsonEngine
import java.io.File
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json

class MissionReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val stateFile = File(applicationContext.filesDir, "superlearning_state_v1.json")
        if (!stateFile.exists()) return Result.success()

        val json = Json { ignoreUnknownKeys = true }
        val saved = runCatching {
            json.decodeFromString<SavedAppState>(stateFile.readText())
        }.getOrNull() ?: return Result.success()

        val nowMs = System.currentTimeMillis()
        val urgentCount = saved.chapterProgress.values.count { progress ->
            progress.status == ContractStatus.ACTIVE &&
                progress.deadlineEpochMs - nowMs in 1L..(6L * ParkinsonEngine.HOUR_MS)
        }
        val today = LocalDate.now().toEpochDay()
        val fireUnfedToday = saved.profile.lastStudyEpochDay < today

        if (urgentCount > 0) {
            postNotification(
                id = 1001,
                title = "Parkinson Deadline Alert!",
                body = "$urgentCount active Chapter Boss challenge(s) have under 6 hours left. Strike now!",
            )
        } else if (fireUnfedToday && saved.profile.streakDays > 0) {
            postNotification(
                id = 1002,
                title = "Keep Your ${saved.profile.streakDays}-Day Fire Alive",
                body = "Knock out 1 quick recorded lecture + Boss quiz today to hold your streak.",
            )
        }

        return Result.success()
    }

    @SuppressLint("MissingPermission")
    private fun postNotification(id: Int, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(id, notification)
    }

    companion object {
        const val CHANNEL_ID = "superlearning_missions"
        private const val WORK_NAME = "superlearning_mission_check"

        fun createChannel(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Parkinson Missions & Streak Alerts",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Alerts before Parkinson's Law deadlines expire and streak reminders."
            }
            manager.createNotificationChannel(channel)
        }

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<MissionReminderWorker>(4, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
