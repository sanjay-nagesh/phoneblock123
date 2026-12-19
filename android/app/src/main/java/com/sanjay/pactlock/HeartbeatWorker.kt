package com.sanjay.pactlock

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** Every ~15 min: tell the backend we're alive and healthy, and pick up approvals. */
class HeartbeatWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        val c = applicationContext
        if (Store.backendUrl(c).isEmpty()) return Result.success()
        return try {
            Api.call(c, Tamper.heartbeatParams(c))
            Store.setLastBeat(c, System.currentTimeMillis())
            Requests.poll(c)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        fun schedule(c: Context) {
            val req = PeriodicWorkRequestBuilder<HeartbeatWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(c.applicationContext)
                .enqueueUniquePeriodicWork("heartbeat", ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}
