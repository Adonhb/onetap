package com.adonhb.onetap.notify

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.adonhb.onetap.MainActivity
import com.adonhb.onetap.R
import com.adonhb.onetap.data.SettingsStore
import com.adonhb.onetap.domain.Rules
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object Reminders {
    const val CHANNEL_REMINDER = "reminder"
    const val CHANNEL_ALERT = "alert"
    const val EXTRA_DATE = "date"
    const val ACTION_OK = "com.adonhb.onetap.action.OK"
    const val ACTION_PASS = "com.adonhb.onetap.action.PASS"

    private const val NOTIF_REMINDER = 1001
    private const val NOTIF_ALERT = 1002
    private const val REQ_ALARM = 2001
    private const val REQ_OPEN_APP = 2002
    private const val REQ_OK = 2003
    private const val REQ_PASS = 2004

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_REMINDER) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_REMINDER,
                    "每日提醒",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
        if (manager.getNotificationChannel(CHANNEL_ALERT) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ALERT,
                    "打卡异常",
                    NotificationManager.IMPORTANCE_HIGH
                )
            )
        }
    }

    fun showReminder(context: Context, date: LocalDate) {
        ensureChannels(context)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIF_REMINDER, buildReminder(context, date))
    }

    private fun buildReminder(context: Context, date: LocalDate): Notification {
        val openApp = PendingIntent.getActivity(
            context,
            REQ_OPEN_APP,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val text = date.format(DateTimeFormatter.ofPattern("M 月 d 日")) + " · 今天怎么样？"

        return NotificationCompat.Builder(context, CHANNEL_REMINDER)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(SettingsStore.habitName)
            .setContentText(text)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .addAction(0, "OK", actionIntent(context, ACTION_OK, date, REQ_OK))
            .addAction(0, "PASS", actionIntent(context, ACTION_PASS, date, REQ_PASS))
            .build()
    }

    private fun actionIntent(
        context: Context,
        action: String,
        date: LocalDate,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, ActionReceiver::class.java)
            .setAction(action)
            .putExtra(EXTRA_DATE, date.toString())
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun cancelReminder(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.cancel(NOTIF_REMINDER)
    }

    /** 落库失败时的兜底通知：绝不能静默丢一次打卡。 */
    fun showSaveFailed(context: Context) {
        ensureChannels(context)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val openApp = PendingIntent.getActivity(
            context,
            REQ_OPEN_APP,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ALERT)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("打卡未保存")
            .setContentText("写入失败，请打开 App 重试。")
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        manager.notify(NOTIF_ALERT, notification)
    }

    /** 每次只排下一次提醒：触发后立刻重排，避免长期批量排程被系统清理。 */
    fun scheduleNext(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = PendingIntent.getBroadcast(
            context,
            REQ_ALARM,
            Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        manager.cancel(pending)

        val now = System.currentTimeMillis()
        var date = LocalDate.now()
        var trigger = triggerAt(date)
        var guard = 0
        while ((trigger <= now || !Rules.isRemindDay(date)) && guard < 400) {
            guard++
            date = date.plusDays(1)
            trigger = triggerAt(date)
        }

        val exactAllowed = Build.VERSION.SDK_INT < 31 || manager.canScheduleExactAlarms()
        if (exactAllowed) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        }
    }

    private fun triggerAt(date: LocalDate): Long =
        date.atTime(LocalTime.of(SettingsStore.remindHour, SettingsStore.remindMinute))
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
}
