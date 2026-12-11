package pk.homigocare.core.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import pk.homigocare.core.services.HomigoConsole
import java.util.concurrent.TimeUnit

object NativeDeviceActions {
    fun dialNumber(context: Context, phone: String): Boolean {
        val clean = phone.trim()
        if (clean.isEmpty()) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.parse("tel:$clean")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.onFailure {
            HomigoConsole.warn("DeviceActions", "Unable to open dialer: ${it.message}")
        }.getOrDefault(false)
    }

    fun addAppointmentToCalendar(
        context: Context,
        title: String,
        description: String,
        location: String,
        startMillis: Long,
        durationMinutes: Int = 30,
    ): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, title)
                putExtra(CalendarContract.Events.DESCRIPTION, description)
                putExtra(CalendarContract.Events.EVENT_LOCATION, location)
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
                putExtra(
                    CalendarContract.EXTRA_EVENT_END_TIME,
                    startMillis + durationMinutes * 60_000L,
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.onFailure {
            HomigoConsole.warn("DeviceActions", "Unable to open calendar: ${it.message}")
        }.getOrDefault(false)
    }

    fun shareText(context: Context, subject: String, text: String): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(intent, subject).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.onFailure {
            HomigoConsole.warn("DeviceActions", "Unable to share text: ${it.message}")
        }.getOrDefault(false)
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }
}

object NetworkConnectivity {
    fun isOnlineNow(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun onlineFlow(context: Context): Flow<Boolean> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            trySend(true)
            close()
            return@callbackFlow
        }
        trySend(isOnlineNow(context))
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(true)
            }

            override fun onLost(network: Network) {
                trySend(isOnlineNow(context))
            }
        }
        val req = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching { cm.registerNetworkCallback(req, callback) }
        awaitClose {
            runCatching { cm.unregisterNetworkCallback(callback) }
        }
    }
}

class HomigoReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : Worker(appContext, params) {

    override fun doWork(): Result {
        val title = inputData.getString(KEY_TITLE).orEmpty().ifBlank { "Appointment reminder" }
        val body = inputData.getString(KEY_BODY).orEmpty().ifBlank { "Your visit starts in 1 hour." }
        val id = inputData.getString(KEY_ID).orEmpty().hashCode()

        ensureChannel(applicationContext)

        val launchIntent = applicationContext.packageManager
            .getLaunchIntentForPackage(applicationContext.packageName)
            ?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }

        val pendingIntent = if (launchIntent != null) {
            PendingIntent.getActivity(
                applicationContext,
                id,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        } else {
            null
        }

        val smallIcon = applicationContext.applicationInfo.icon
            .takeIf { it != 0 } ?: android.R.drawable.ic_dialog_info

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(smallIcon)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(id, notification)
        }
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "homigo_care_reminders"
        const val CHANNEL_NAME = "Appointment reminders"
        const val KEY_ID = "reminder_id"
        const val KEY_TITLE = "reminder_title"
        const val KEY_BODY = "reminder_body"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        CHANNEL_NAME,
                        NotificationManager.IMPORTANCE_HIGH,
                    ).apply {
                        description = "Reminders 1 hour before scheduled Homigo Care visits"
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }
    }
}

object ReminderScheduler {
    fun scheduleOneHourBefore(
        context: Context,
        appointmentId: String,
        title: String,
        body: String,
        visitStartMillis: Long?,
    ) {
        if (visitStartMillis == null) return
        val triggerAt = visitStartMillis - 60 * 60_000L
        val delayMs = triggerAt - System.currentTimeMillis()
        if (delayMs <= 0L) return

        HomigoReminderWorker.ensureChannel(context)
        val work = OneTimeWorkRequestBuilder<HomigoReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(
                Data.Builder()
                    .putString(HomigoReminderWorker.KEY_ID, appointmentId)
                    .putString(HomigoReminderWorker.KEY_TITLE, title)
                    .putString(HomigoReminderWorker.KEY_BODY, body)
                    .build(),
            )
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "homigo_reminder_$appointmentId",
            ExistingWorkPolicy.REPLACE,
            work,
        )
    }

    fun cancel(context: Context, appointmentId: String) {
        runCatching {
            WorkManager.getInstance(context).cancelUniqueWork("homigo_reminder_$appointmentId")
        }
    }
}
