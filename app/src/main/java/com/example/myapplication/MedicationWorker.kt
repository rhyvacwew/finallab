package com.example.myapplication

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class MedicationWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val medicationId = inputData.getInt("medication_id", -1)
        val medicationName = inputData.getString("medication_name") ?: "Medication"
        val dosage = inputData.getString("medication_dosage") ?: ""

        if (medicationId == -1) return Result.failure()

        showNotification(medicationId, medicationName, dosage)

        return Result.success()
    }

    private fun showNotification(id: Int, name: String, dosage: String) {
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "medication_reminders"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Medication Reminders",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }

        val markAsTakenIntent = Intent(applicationContext, MarkAsTakenReceiver::class.java).apply {
            putExtra("medication_id", id)
        }
        val markAsTakenPendingIntent = PendingIntent.getBroadcast(
            applicationContext,
            id,
            markAsTakenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(name)
            .setContentText("$dosage - Time to take your meds!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(android.R.drawable.ic_menu_save, "Mark as Taken", markAsTakenPendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(id, notification)
    }
}
