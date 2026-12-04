package et.ethiobridge.app

import android.app.Application

class EthioBridgeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: EthioBridgeApp
            private set
    }
}
