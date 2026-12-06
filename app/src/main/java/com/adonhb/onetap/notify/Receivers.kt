package com.adonhb.onetap.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.adonhb.onetap.data.SettingsStore
import com.adonhb.onetap.data.Status
import com.adonhb.onetap.data.TaskStore
import com.adonhb.onetap.domain.Rules
import java.time.LocalDate

/** 到点：只处理这个任务自己的通知，然后给自己排下一次。 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra(Reminders.EXTRA_TASK_ID)
        val task = taskId?.let { TaskStore.find(it) }
        if (task == null) {
            // 没有任务归属（例如升级前留下的旧闹钟）：全量重排后退出。
            Reminders.scheduleAll(context)
            return
        }
        val today = LocalDate.now()
        if (Rules.isRemindDay(task, today) && task.record(today) == null) {
            Reminders.showReminder(context, task, today)
        }
        Reminders.scheduleTask(context, task)
    }
}

/**
 * 通知栏按钮：不启动 UI，直接落库（PRD FR-5）。
 * 只写 action 所属的那一个任务，其他任务不受影响。
 */
class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val taskId = intent.getStringExtra(Reminders.EXTRA_TASK_ID)
        val date = intent.getStringExtra(Reminders.EXTRA_DATE)
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: LocalDate.now()
        val status = if (intent.action == Reminders.ACTION_OK) Status.OK else Status.PASS

        Thread {
            if (taskId == null) {
                pending.finish()
                return@Thread
            }
            val window = SettingsStore.editWindowDays
            val inWindow = window > 0 && !date.isBefore(LocalDate.now().minusDays(window.toLong()))
            if (!inWindow) {
                Reminders.showOutOfWindow(context)
                Reminders.cancelNotification(context, taskId)
            } else {
                val saved = runCatching {
                    TaskStore.setRecord(taskId, date, status, source = 1)
                }.getOrDefault(false)
                if (!saved) Reminders.showSaveFailed(context)
                Reminders.cancelNotification(context, taskId)
            }
            pending.finish()
        }.start()
    }
}

/** 重启 / 应用更新后为所有任务重排（PRD E4）。 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.scheduleAll(context)
    }
}
