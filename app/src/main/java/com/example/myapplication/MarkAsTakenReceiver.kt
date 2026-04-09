package com.example.myapplication

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MarkAsTakenReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra("medication_id", -1)
        if (id != -1) {
            val database = AppDatabase.getDatabase(context)
            val dao = database.medicationDao()

            CoroutineScope(Dispatchers.IO).launch {
                val medication = dao.getMedicationById(id)
                medication?.let {
                    dao.updateMedication(it.copy(isTaken = true))
                }
                NotificationManagerCompat.from(context).cancel(id)
            }
        }
    }
}
