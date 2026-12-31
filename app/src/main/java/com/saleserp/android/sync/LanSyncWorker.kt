package com.saleserp.android.sync

import android.content.Context
import android.provider.Settings
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.saleserp.android.data.local.AppDatabase
import com.saleserp.android.data.prefs.MasterIpSettingsStore
import java.util.concurrent.TimeUnit

class LanSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!NetworkUtils.isConnectedToWifiOrLan(applicationContext)) {
            return Result.retry()
        }

        val store = MasterIpSettingsStore(applicationContext)
        val settings = store.current()
        if (!settings.autoSyncOnLan && !inputData.getBoolean("manual", false)) {
            return Result.success()
        }

        val db = AppDatabase.getInstance(applicationContext)
        val dao = db.syncOutboxDao()
        val batch = dao.getPendingBatch()
        if (batch.isEmpty()) return Result.success()

        val api = MasterSyncApi()
        val ping = api.pingMaster(settings)
        if (!ping.reachable) return Result.retry()

        val androidId = Settings.Secure.getString(
            applicationContext.contentResolver,
            Settings.Secure.ANDROID_ID
        ) ?: "AND-DEVICE"

        val result = api.exportBatch(settings, androidId, batch)
        return if (result.isSuccess) {
            dao.markBatchSynced(batch.map { it.queueId }, java.time.Instant.now().toString())
            Result.success()
        } else {
            val err = result.exceptionOrNull()?.message ?: "تعذر الإرسال للماستر"
            dao.markBatchFailed(batch.map { it.queueId }, err)
            Result.retry()
        }
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "master_lan_periodic_sync"
        private const val IMMEDIATE_WORK_NAME = "master_lan_immediate_sync"

        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED) // Wi-Fi / LAN
                .build()
            val req = PeriodicWorkRequestBuilder<LanSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }

        fun triggerImmediate(context: Context) {
            val req = OneTimeWorkRequestBuilder<LanSyncWorker>()
                .setInputData(androidx.work.workDataOf("manual" to true))
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                req
            )
        }
    }
}