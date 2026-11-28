package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.preferences.UserPreferences
import com.example.data.repository.FirestoreAppRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val currentUser = Firebase.auth.currentUser ?: return Result.success()
        val uid = currentUser.uid
        if (uid.isBlank()) return Result.success()

        return try {
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            val dao = AppDatabase.getDatabase(applicationContext, scope).appDao()
            val prefs = UserPreferences.getInstance(applicationContext)
            val repo = FirestoreAppRepository(
                context = applicationContext,
                userId = uid,
                appDao = dao,
                preferences = prefs
            )
            val syncResult = repo.forceSyncNow()
            if (syncResult.isSuccess) {
                Result.success()
            } else {
                Result.retry()
            }
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "catat_jualan_hourly_auto_backup"
    }
}
