package com.aico.mobile.comfy

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.aico.mobile.MainActivity
import com.aico.mobile.data.comfyui.ComfyNotificationText
import com.aico.mobile.data.comfyui.ComfyUiRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class ComfyQueueService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var repository: ComfyUiRepository

    override fun onCreate() {
        super.onCreate()
        repository = (application as com.aico.mobile.AicoApplication).graph.comfy
        createChannel()
        startForeground(NOTIFICATION_ID, buildNotification(null, repository.queuePaused.value))
        scope.launch {
            combine(
                repository.activeJobs,
                repository.progressByPrompt,
                repository.queuePaused,
            ) { jobs, progress, paused ->
                Triple(jobs, progress, paused)
            }.collect { (jobs, progress, paused) ->
                val content = ComfyNotificationText.forState(jobs, paused, progress)
                if (content == null) {
                    stopSelf()
                } else {
                    notify(content.title, content.body, paused, progress.values.singleOrNull())
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE -> {
                if (repository.queuePaused.value) repository.resumeQueue() else repository.pauseQueue()
            }
        }
        refreshNotification()
        return START_STICKY
    }

    private fun refreshNotification() {
        val content = ComfyNotificationText.forState(
            activeJobs = repository.activeJobs.value,
            paused = repository.queuePaused.value,
            progressByPrompt = repository.progressByPrompt.value,
        )
        if (content == null) {
            stopSelf()
        } else {
            notify(content.title, content.body, repository.queuePaused.value, null)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun notify(
        title: String,
        body: String,
        paused: Boolean,
        progress: com.aico.mobile.data.comfyui.ComfyProgress?,
    ) {
        val notification = buildNotification(
            com.aico.mobile.data.comfyui.ComfyNotificationContent(title, body),
            paused,
        )
        runCatching {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(
        content: com.aico.mobile.data.comfyui.ComfyNotificationContent?,
        paused: Boolean,
    ): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val toggle = PendingIntent.getService(
            this,
            1,
            Intent(this, ComfyQueueService::class.java).setAction(ACTION_TOGGLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(content?.title ?: "Aico · ComfyUI 队列")
            .setContentText(content?.body ?: "任务正在后台运行")
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .addAction(
                if (paused) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause,
                if (paused) "恢复队列" else "暂停队列",
                toggle,
            )
            .build()
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Aico 生成任务",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "ComfyUI 生成进度与队列状态"
                setShowBadge(false)
            },
        )
    }

    companion object {
        private const val CHANNEL_ID = "aico_comfy_queue"
        private const val NOTIFICATION_ID = 7401
        private const val ACTION_TOGGLE = "com.aico.mobile.comfy.TOGGLE_QUEUE"

        fun start(context: Context) {
            runCatching {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, ComfyQueueService::class.java),
                )
            }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, ComfyQueueService::class.java)) }
        }
    }
}
