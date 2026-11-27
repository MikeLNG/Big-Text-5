package app.bigtext5

import android.app.Application

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        Pins.ensureChannel(this)
    }
}
