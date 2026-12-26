package com.agentsdeck.soascanner

import android.app.Application
import android.content.Context
import com.agentsdeck.soascanner.data.AppDatabase
import com.agentsdeck.soascanner.data.OutboundRepository
import com.agentsdeck.soascanner.data.SettingsRepository
import com.agentsdeck.soascanner.data.TransferRepository
import com.agentsdeck.soascanner.lookup.LookupConfig
import com.agentsdeck.soascanner.lookup.ProductLookupClient

class AppContainer(context: Context) {
    val database: AppDatabase = AppDatabase.get(context)
    val repository: TransferRepository = TransferRepository(database)
    val settings: SettingsRepository = SettingsRepository(context)
    val outboundRepository: OutboundRepository = OutboundRepository(database)
    val productLookup: ProductLookupClient = ProductLookupClient(
        config = {
            LookupConfig(
                baseUrl = settings.lookupBaseUrl.value,
                storeNumber = settings.lookupStoreNumber.value,
                entity = settings.lookupEntity.value
            )
        }
    )
}

class SoaApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
