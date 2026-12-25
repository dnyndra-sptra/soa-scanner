package com.agentsdeck.soascanner

import android.app.Application
import android.content.Context
import com.agentsdeck.soascanner.data.AppDatabase
import com.agentsdeck.soascanner.data.SettingsRepository
import com.agentsdeck.soascanner.data.TransferRepository

class AppContainer(context: Context) {
    val database: AppDatabase = AppDatabase.get(context)
    val repository: TransferRepository = TransferRepository(database)
    val settings: SettingsRepository = SettingsRepository(context)
}

class SoaApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
