package com.example.myapplication

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val database = AppDatabase.getDatabase(context)
            val dao = database.medicationDao()
            val workManager = WorkManager.getInstance(context)

            CoroutineScope(Dispatchers.IO).launch {
                val medications = dao.getAllMedications().first()
                for (medication in medications) {
                    if (!medication.isTaken) {
                        val currentTime = System.currentTimeMillis()
                        val delay = medication.targetTime - currentTime
                        if (delay > 0) {
                            val constraints = Constraints.Builder()
                                .setRequiresBatteryNotLow(true)
                                .build()

                            val workRequest = OneTimeWorkRequestBuilder<MedicationWorker>()
                                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                                .setConstraints(constraints)
                                .addTag("medication_${medication.id}")
                                .build()

                            workManager.enqueue(workRequest)
                        }
                    }
                }
            }
        }
    }
}
