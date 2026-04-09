package com.example.myapplication

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class MedicationViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getDatabase(application).medicationDao()
    private val workManager = WorkManager.getInstance(application)

    val allMedications: Flow<List<Medication>> = dao.getAllMedications()

    fun addMedication(name: String, dosage: String, frequency: String, targetTime: Long) {
        viewModelScope.launch {
            val medication = Medication(
                name = name,
                dosage = dosage,
                frequency = frequency,
                targetTime = targetTime
            )
            val id = dao.insertMedication(medication).toInt()
            scheduleWork(id, name, dosage, targetTime)
        }
    }

    fun updateMedication(medication: Medication) {
        viewModelScope.launch {
            dao.updateMedication(medication)
            // If time changed, we might need to reschedule, but for CRUD simplicity:
            if (!medication.isTaken) {
                scheduleWork(medication.id, medication.name, medication.dosage, medication.targetTime)
            } else {
                workManager.cancelAllWorkByTag("medication_${medication.id}")
            }
        }
    }

    fun deleteMedication(medication: Medication) {
        viewModelScope.launch {
            dao.deleteMedication(medication)
            workManager.cancelAllWorkByTag("medication_${medication.id}")
        }
    }

    private fun scheduleWork(id: Int, name: String, dosage: String, targetTime: Long) {
        val currentTime = System.currentTimeMillis()
        val delay = targetTime - currentTime

        if (delay > 0) {
            val data = workDataOf(
                "medication_id" to id,
                "medication_name" to name,
                "medication_dosage" to dosage
            )

            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .build()

            val workRequest = OneTimeWorkRequestBuilder<MedicationWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setConstraints(constraints)
                .setInputData(data)
                .addTag("medication_$id")
                .build()

            workManager.enqueueUniqueWork(
                "medication_$id",
                ExistingWorkPolicy.REPLACE,
                workRequest
            )
        }
    }
}
