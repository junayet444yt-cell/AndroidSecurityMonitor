package com.example.secmon.monitoring

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.work.*
import com.example.secmon.data.Store
import com.example.secmon.detection.Scanner
import java.util.concurrent.TimeUnit

class ScanWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val fresh = Store(applicationContext).record(Scanner(applicationContext).scan())
        val allowed = Build.VERSION.SDK_INT < 33 || applicationContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (allowed) {
            val manager = applicationContext.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel("alerts", "Security alerts", NotificationManager.IMPORTANCE_DEFAULT))
            fresh.forEach {
                val n = android.app.Notification.Builder(applicationContext, "alerts")
                    .setSmallIcon(android.R.drawable.ic_lock_lock)
                    .setContentTitle("${it.severity}: ${it.title}").setContentText(it.advice).build()
                manager.notify(it.id.hashCode(), n)
            }
        }
        return Result.success()
    }

    companion object {
        /** WorkManager restores this after reboot; Doze may delay it. */
        fun set(context: Context, on: Boolean) {
            val work = WorkManager.getInstance(context)
            if (on) work.enqueueUniquePeriodicWork("scan", ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<ScanWorker>(12, TimeUnit.HOURS).build())
            else work.cancelUniqueWork("scan")
        }
    }
}
