package com.thebugbusters.noriweatherapp

import android.app.Application
import com.thebugbusters.noriweatherapp.di.appModules
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

/** Ponto de entrada do processo: inicia a injeção de dependência. */
class NoriApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            // Logs do Koin só em debug; em release nada vai para o Logcat.
            androidLogger(if (BuildConfig.DEBUG) Level.ERROR else Level.NONE)
            androidContext(this@NoriApp)
            modules(appModules)
        }
    }
}
