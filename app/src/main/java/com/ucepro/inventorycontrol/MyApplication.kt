package com.ucepro.inventorycontrol

import android.app.Application
import androidx.lifecycle.ProcessLifecycleOwner
import com.ucepro.inventorycontrol.core.backup.cloud.CloudAutoBackupObserver
import com.ucepro.inventorycontrol.core.backup.cloud.CloudBackupScheduler
import com.ucepro.inventorycontrol.core.data.preferences.CloudBackupPrefs
import com.ucepro.inventorycontrol.core.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.startKoin
import org.koin.java.KoinJavaComponent.getKoin

class MyApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        startKoin {
            androidContext(this@MyApplication)
            workManagerFactory()
            modules(appModule)
        }

        val koin = getKoin()
        val prefs = koin.get<CloudBackupPrefs>()
        val scheduler = koin.get<CloudBackupScheduler>()

        ProcessLifecycleOwner.get().lifecycle.addObserver(
            CloudAutoBackupObserver(prefs, scheduler)
        )
    }
}
