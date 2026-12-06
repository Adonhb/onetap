package com.adonhb.onetap.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.adonhb.onetap.data.CheckInStore
import com.adonhb.onetap.data.Status
import com.adonhb.onetap.domain.Rules
import java.time.LocalDate

/** 到点：发通知，并排下一次。 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val today = LocalDate.now()
        if (Rules.isRemindDay(today) && CheckInStore.get(today) == null) {
            Reminders.showReminder(context, today)
        }
        Reminders.scheduleNext(context)
    }
}

/** 通知栏按钮：不启动 UI，直接落库。 */
class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val date = intent.getStringExtra(Reminders.EXTRA_DATE)
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: LocalDate.now()
        val status = if (intent.action == Reminders.ACTION_OK) Status.OK else Status.PASS

        Thread {
            val saved = runCatching { CheckInStore.set(date, status, source = 1) }.getOrDefault(false)
            if (!saved) Reminders.showSaveFailed(context)
            Reminders.cancelReminder(context)
            pendingResult.finish()
        }.start()
    }
}

/** 重启 / 应用更新后重排提醒。 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.scheduleNext(context)
    }
}
