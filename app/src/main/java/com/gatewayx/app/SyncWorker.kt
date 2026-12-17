package com.gatewayx.app

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker.Result
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.io.IOException
import java.util.concurrent.TimeUnit

// Queue me pade SMS server ko bhejta hai. Net band ho to retry hota hai,
// net aate hi apne aap chal jata hai (NetworkType.CONNECTED constraint).
class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val store = Store(applicationContext)
        val key = store.apiKey ?: return Result.success()
        var failed = false

        for (body in store.queue()) {
            try {
                Api.sendSms(key, body)
                store.remove(body)
            } catch (e: ApiException) {
                when (e.code) {
                    401, 403 -> return Result.success()   // key revoke/blocked: wait karo
                    422 -> store.remove(body)            // SMS parse nahi hua: drop
                    else -> failed = true
                }
            } catch (e: IOException) {
                return Result.retry()                    // net nahi hai
            }
        }
        return if (failed) Result.retry() else Result.success()
    }

    companion object {
        fun enqueue(ctx: Context) {
            val req = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(ctx)
                .enqueueUniqueWork("gx-sync", ExistingWorkPolicy.APPEND_OR_REPLACE, req)
        }
    }
}
