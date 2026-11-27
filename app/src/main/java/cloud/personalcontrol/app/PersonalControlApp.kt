package cloud.personalcontrol.app

import android.app.Application
import cloud.personalcontrol.app.data.local.OfflineCache
import cloud.personalcontrol.app.data.local.TokenStore
import cloud.personalcontrol.app.data.remote.NetworkModule
import cloud.personalcontrol.app.data.repository.PersonalControlRepository
import cloud.personalcontrol.app.widget.WidgetSyncWorker

class PersonalControlApp : Application() {

    lateinit var tokenStore: TokenStore
        private set

    lateinit var offlineCache: OfflineCache
        private set

    lateinit var repository: PersonalControlRepository
        private set

    override fun onCreate() {
        super.onCreate()
        tokenStore = TokenStore(this)
        offlineCache = OfflineCache(this)
        val api = NetworkModule.createApi(tokenStore)
        repository = PersonalControlRepository(this, api, tokenStore, offlineCache)
        WidgetSyncWorker.schedule(this)
    }
}
