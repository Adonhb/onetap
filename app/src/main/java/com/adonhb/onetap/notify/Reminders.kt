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
import com.adonhb.onetap.data.Task
import com.adonhb.onetap.data.TaskStore
import com.adonhb.onetap.domain.Rules
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 每任务一条通知、一个闹钟（PRD D9 / FR-4）。
 * 通知 ID 与 PendingIntent requestCode 都由 taskId 派生，互不覆盖。
 */
object Reminders {
    const val CHANNEL_REMINDER = "reminder"
    const val CHANNEL_ALERT = "alert"

    const val EXTRA_TASK_ID = "taskId"
    const val EXTRA_DATE = "date"
    const val EXTRA_OPEN_TASK = "openTaskId"

    const val ACTION_OK = "com.adonhb.onetap.action.OK"
    const val ACTION_PASS = "com.adonhb.onetap.action.PASS"

    private const val NOTIF_ALERT = 9001

    private val dateFormat = DateTimeFormatter.ofPattern("M 月 d 日")

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_REMINDER) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_REMINDER,
                    "每日提醒",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "每个任务到点提醒一次，不再补发" }
            )
        }
        if (manager.getNotificationChannel(CHANNEL_ALERT) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ALERT,
                    "打卡异常",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "写入失败或超出补打卡范围时提示" }
            )
        }
    }

    fun notificationId(taskId: String): Int = ("n:$taskId").hashCode() and 0x7fffffff
    private fun requestCode(tag: String, taskId: String): Int = ("$tag:$taskId").hashCode()

    // ---------- 提醒 ----------

    fun showReminder(context: Context, task: Task, date: LocalDate) {
        ensureChannels(context)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.notify(notificationId(task.id), buildReminder(context, task, date))
    }

    private fun buildReminder(context: Context, task: Task, date: LocalDate): Notification {
        val open = PendingIntent.getActivity(
            context,
            requestCode("open", task.id),
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_OPEN_TASK, task.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val text = date.format(dateFormat) + " · 今天怎么样？"

        return NotificationCompat.Builder(context, CHANNEL_REMINDER)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(task.name)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .addAction(0, "OK", actionIntent(context, task.id, date, true))
            .addAction(0, "PASS", actionIntent(context, task.id, date, false))
            .build()
    }

    private fun actionIntent(
        context: Context,
        taskId: String,
        date: LocalDate,
        ok: Boolean
    ): PendingIntent {
        val intent = Intent(context, ActionReceiver::class.java)
            .setAction(if (ok) ACTION_OK else ACTION_PASS)
            .putExtra(EXTRA_TASK_ID, taskId)
            .putExtra(EXTRA_DATE, date.toString())
        return PendingIntent.getBroadcast(
            context,
            requestCode(if (ok) "ok" else "pass", taskId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun cancelNotification(context: Context, taskId: String) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.cancel(notificationId(taskId))
    }

    /** 落库失败时的兜底：绝不能静默丢一次打卡（PRD E11）。 */
    fun showSaveFailed(context: Context) {
        ensureChannels(context)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val open = PendingIntent.getActivity(
            context,
            requestCode("open", "alert"),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        manager.notify(
            NOTIF_ALERT,
            NotificationCompat.Builder(context, CHANNEL_ALERT)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("打卡未保存")
                .setContentText("写入失败，请打开 App 重试。")
                .setContentIntent(open)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
        )
    }

    /** 超出补打卡窗口时点旧通知：不静默丢弃，告诉用户为什么没记上。 */
    fun showOutOfWindow(context: Context) {
        ensureChannels(context)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val open = PendingIntent.getActivity(
            context,
            requestCode("open", "window"),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        manager.notify(
            NOTIF_ALERT,
            NotificationCompat.Builder(context, CHANNEL_ALERT)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("已超过可补打范围")
                .setContentText("这条提醒的日期太早，没有记录。可在 App 里手动修改近几天的日期。")
                .setContentIntent(open)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
        )
    }

    // ---------- 排程 ----------

    private fun alarmIntent(context: Context, taskId: String): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            requestCode("alarm", taskId),
            Intent(context, ReminderReceiver::class.java)
                .putExtra(EXTRA_TASK_ID, taskId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    /**
     * 每次只排下一次：触发后立刻重排，避免一次性排满全年被系统清理。
     * 今天已过点或今天不是提醒日，就往后跳过。
     */
    fun scheduleTask(context: Context, task: Task) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = alarmIntent(context, task.id)
        manager.cancel(pending)

        val now = System.currentTimeMillis()
        var date = LocalDate.now()
        var trigger = triggerAt(task, date)
        var guard = 0
        while ((trigger <= now || !Rules.isRemindDay(task, date)) && guard < 400) {
            guard++
            date = date.plusDays(1)
            trigger = triggerAt(task, date)
        }
        if (trigger <= now) return

        val exact = Build.VERSION.SDK_INT < 31 || manager.canScheduleExactAlarms()
        if (exact) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        }
    }

    fun scheduleAll(context: Context) {
        TaskStore.all().forEach { scheduleTask(context, it) }
    }

    fun cancelTask(context: Context, taskId: String) {
        val manager = context.getSystemService(AlarmManager::class.java)
        manager?.cancel(alarmIntent(context, taskId))
        cancelNotification(context, taskId)
    }

    private fun triggerAt(task: Task, date: LocalDate): Long =
        date.atTime(task.time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
}
