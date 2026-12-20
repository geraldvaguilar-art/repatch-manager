package app.revanced.manager.domain.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.revanced.manager.MainActivity
import app.revanced.manager.R
import app.revanced.manager.domain.manager.PreferencesManager
import app.revanced.manager.domain.repository.PatchBundleRepository
import app.revanced.manager.util.tag
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

/**
 * Periodically checks the remote patch sources for new versions and posts a notification.
 * Nothing is downloaded in the background: the update itself happens when the app is opened.
 */
class PatchUpdateCheckWorker(
    context: Context,
    parameters: WorkerParameters
) : CoroutineWorker(context, parameters), KoinComponent {
    private val prefs: PreferencesManager by inject()
    private val patchBundleRepository: PatchBundleRepository by inject()

    override suspend fun doWork(): Result {
        if (!prefs.patchUpdateNotifications.get()) return Result.success()

        val outdated = try {
            patchBundleRepository.checkForUpdatesSilently().toSet()
        } catch (e: Exception) {
            Log.w(tag, "Patch update check failed", e)
            return Result.retry()
        }

        // Only notify about a given set of updates once.
        if (outdated == prefs.lastNotifiedPatchUpdates.get()) return Result.success()
        prefs.lastNotifiedPatchUpdates.update(outdated)

        if (outdated.isNotEmpty()) notify(outdated.sorted())

        return Result.success()
    }

    private fun notify(names: List<String>) {
        val context = applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.patch_update_notification_channel),
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )

        val intent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.patch_update_notification_title))
            .setContentText(
                context.getString(R.string.patch_update_notification_text, names.joinToString())
            )
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    context.getString(R.string.patch_update_notification_text, names.joinToString())
                )
            )
            .setContentIntent(intent)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            Log.w(tag, "Missing notification permission", e)
        }
    }

    companion object {
        private const val WORK_NAME = "patch-update-check"
        private const val CHANNEL_ID = "repatch-patch-updates"
        private const val NOTIFICATION_ID = 4210

        fun schedule(context: Context, enabled: Boolean) {
            val workManager = WorkManager.getInstance(context)
            if (!enabled) {
                workManager.cancelUniqueWork(WORK_NAME)
                return
            }

            val request = PeriodicWorkRequestBuilder<PatchUpdateCheckWorker>(12, TimeUnit.HOURS)
                // Do not run right at app start, where the app already checks for updates itself.
                .setInitialDelay(6, TimeUnit.HOURS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()

            workManager.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
