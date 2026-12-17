package com.gatewayx.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// Har 60 second heartbeat bhejta hai (server ko pata rahe phone online hai)
// aur pending SMS queue ko sync karta hai.
class HeartbeatService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        val note: Notification = NotificationCompat.Builder(this, CHANNEL)
            .setContentTitle("GATEWAY X")
            .setContentText("Live — payments monitor ho rahe hain")
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(1, note)
        }

        if (job == null) {
            val appCtx: Context = applicationContext
            job = scope.launch {
                while (isActive) {
                    val key = Store(appCtx).apiKey
                    if (key != null) {
                        try { Api.heartbeat(key) } catch (e: Exception) { }
                        SyncWorker.enqueue(appCtx)
                    }
                    delay(60_000)
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        job?.cancel()
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(NotificationChannel(CHANNEL, "GATEWAY X", NotificationManager.IMPORTANCE_LOW))
        }
    }

    companion object {
        const val CHANNEL = "gx_live"

        fun start(ctx: Context) {
            ContextCompat.startForegroundService(ctx, Intent(ctx, HeartbeatService::class.java))
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, HeartbeatService::class.java))
        }
    }
}
