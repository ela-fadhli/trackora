package tn.enicarthage.trackora

import android.app.Application
import tn.enicarthage.trackora.di.AppContainer

class TrackoraApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        container = AppContainer(this)
    }

    companion object {
        @Volatile
        private var instance: TrackoraApp? = null
        fun get(): TrackoraApp = requireNotNull(instance)
    }
}
