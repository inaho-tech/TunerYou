package app.hush.music.data.offline

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import app.hush.music.HushApplication
import app.hush.music.MainActivity
import app.hush.music.core.model.Track
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withTimeout

class OfflineDownloadWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {
    private val track = inputData.toTrack()
    private val notificationId = 20_000 + (track.id.hashCode() and 0x0FFF)
    private val notificationManager = NotificationManagerCompat.from(appContext)

    override suspend fun getForegroundInfo(): ForegroundInfo = foregroundInfo(0, indeterminate = true)

    override suspend fun doWork(): Result = supervisorScope {
        ensureChannel()
        setForeground(foregroundInfo(0, indeterminate = true))
        val container = (applicationContext as HushApplication).container
        val progressJob: Job = launch {
            container.offline.downloadStates
                .map { it[track.id] }
                .collectLatest { state ->
                    if (state != null && state.error == null) {
                        val percent = (state.progress * 100).toInt().coerceIn(0, 100)
                        setProgress(workDataOf(KEY_PROGRESS to percent))
                        notify(progressNotification(percent, indeterminate = percent <= 0))
                    }
                }
        }
        try {
            container.offline.performDownload(track)
            runCatching {
                withTimeout(20_000L) { container.lyrics.lyrics(track) }
            }
            progressJob.cancel()
            notify(resultNotification("ダウンロード完了", "${track.title}を保存しました"))
            Result.success()
        } catch (cancelled: CancellationException) {
            progressJob.cancel()
            throw cancelled
        } catch (error: Throwable) {
            progressJob.cancel()
            if (runAttemptCount < MAX_RETRIES) {
                notify(resultNotification("再接続を待っています", track.title, ongoing = true))
                Result.retry()
            } else {
                notify(resultNotification("ダウンロードできませんでした", track.title))
                Result.failure(workDataOf(KEY_ERROR to (error.message ?: "ダウンロードできませんでした")))
            }
        }
    }

    private fun foregroundInfo(progress: Int, indeterminate: Boolean): ForegroundInfo {
        val notification = progressNotification(progress, indeterminate)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(notificationId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(notificationId, notification)
        }
    }

    private fun progressNotification(progress: Int, indeterminate: Boolean) =
        NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(app.hush.music.R.drawable.keyline_download)
            .setContentTitle("${track.title}をダウンロード中")
            .setContentText(if (indeterminate) "準備しています" else "$progress%")
            .setProgress(100, progress, indeterminate)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openAppIntent())
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .build()

    private fun resultNotification(title: String, text: String, ongoing: Boolean = false) =
        NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(app.hush.music.R.drawable.keyline_check)
            .setContentTitle(title)
            .setContentText(text)
            .setOnlyAlertOnce(true)
            .setOngoing(ongoing)
            .setAutoCancel(!ongoing)
            .setContentIntent(openAppIntent())
            .build()

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        applicationContext,
        notificationId,
        Intent(applicationContext, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun notify(notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) {
            notificationManager.notify(notificationId, notification)
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = applicationContext.getSystemService(Service.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "ダウンロード", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "オフライン保存の進捗"
                    setSound(null, null)
                },
            )
        }
    }

    private companion object {
        const val CHANNEL_ID = "offline_downloads"
        const val MAX_RETRIES = 3
        const val KEY_PROGRESS = "progress"
        const val KEY_ERROR = "error"
    }
}

internal fun Track.toDownloadWorkData(): Data = workDataOf(
    "trackId" to id,
    "title" to title,
    "artist" to artist,
    "url" to url,
    "thumbnailUrl" to thumbnailUrl,
    "durationSeconds" to durationSeconds,
    "isLive" to isLive,
    "source" to source,
)

private fun Data.toTrack() = Track(
    id = getString("trackId") ?: error("trackId is missing"),
    title = getString("title") ?: "Unknown",
    artist = getString("artist") ?: "Unknown",
    url = getString("url") ?: error("url is missing"),
    thumbnailUrl = getString("thumbnailUrl"),
    durationSeconds = getLong("durationSeconds", 0L),
    isLive = getBoolean("isLive", false),
    source = getString("source") ?: "YouTube",
)
