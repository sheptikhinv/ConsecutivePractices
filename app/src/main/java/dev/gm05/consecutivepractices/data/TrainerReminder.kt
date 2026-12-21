package dev.gm05.consecutivepractices.data

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.gm05.consecutivepractices.MainActivity
import dev.gm05.consecutivepractices.R

private const val CHANNEL_ID = "trainer_reminders"
private const val REMINDER_ID = 1
private const val TRAINER_NAME = "trainerName"

internal class TrainerReminder(private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)

    fun canSchedule(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()

    fun notificationsEnabled(): Boolean {
        val notifications = NotificationManagerCompat.from(context)
        if (!notifications.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        return notifications.getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun schedule(timeMillis: Long, trainerName: String) {
        if (!canSchedule()) throw SecurityException("Exact alarms are disabled")
        val intent = Intent(context, TrainerReminderReceiver::class.java)
            .putExtra(TRAINER_NAME, trainerName)
        val alarm = PendingIntent.getBroadcast(
            context, REMINDER_ID, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMillis, alarm)
    }
}

class TrainerReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return
        val notifications = NotificationManagerCompat.from(context)
        if (!notifications.areNotificationsEnabled()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notifications.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.trainer_reminder_channel),
                    NotificationManager.IMPORTANCE_HIGH,
                ),
            )
        }

        val name = intent.getStringExtra(TRAINER_NAME).orEmpty()
        val text = if (name.isBlank()) context.getString(R.string.trainer_reminder_message)
        else context.getString(R.string.trainer_reminder_message_named, name)
        val openApp = PendingIntent.getActivity(
            context,
            REMINDER_ID,
            Intent.makeMainActivity(ComponentName(context, MainActivity::class.java)),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_clock)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_SOUND)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        notifications.notify(REMINDER_ID, notification)
    }
}
