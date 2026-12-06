package com.adonhb.onetap

import android.app.Application
import com.adonhb.onetap.data.SettingsStore
import com.adonhb.onetap.data.TaskStore
import com.adonhb.onetap.domain.HolidayTable
import com.adonhb.onetap.notify.Reminders

class OneTapApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SettingsStore.init(this)
        TaskStore.init(this)
        HolidayTable.init(this)
        Reminders.ensureChannels(this)
        Reminders.scheduleAll(this)
    }
}
