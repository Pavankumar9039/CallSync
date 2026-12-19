package com.callbridge.app

import android.app.Application
import android.content.Context
import android.telephony.TelephonyManager
import androidx.room.Room
import com.callbridge.app.BuildConfig
import com.callbridge.app.data.local.CallBridgeDatabase
import com.callbridge.app.data.local.CallEventRepository
import com.callbridge.app.data.repository.CallTrailRepository
import com.callbridge.app.data.repository.PairingRepository
import com.callbridge.app.data.repository.SessionRepository
import com.callbridge.app.data.repository.SettingsRepository

class CallBridgeApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(private val appContext: Context) {

    val context: Context = appContext

    private val database by lazy {
        Room.databaseBuilder(appContext, CallBridgeDatabase::class.java, CallBridgeDatabase.NAME)
            .addMigrations(*CallBridgeDatabase.MIGRATIONS)
            .apply {
                if (BuildConfig.DEBUG) {
                    fallbackToDestructiveMigration()
                }
            }
            .build()
    }

    val callEvents = CallEventRepository(database.callEventDao())

    val session = SessionRepository()
    val callTrail = CallTrailRepository()
    val pairing = PairingRepository()
    val settings = SettingsRepository()

    fun regionIso(): String? {
        val telephony = appContext.getSystemService(TelephonyManager::class.java) ?: return null
        return telephony.simCountryIso?.takeIf { it.isNotBlank() }
            ?: telephony.networkCountryIso?.takeIf { it.isNotBlank() }
    }
}
