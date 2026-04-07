package com.ucepro.inventorycontrol.core.backup.cloud

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.ucepro.inventorycontrol.core.data.preferences.CloudBackupPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CloudAutoBackupObserver(
    private val cloudPrefs: CloudBackupPrefs,
    private val scheduler: CloudBackupScheduler
) : DefaultLifecycleObserver {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onStop(owner: LifecycleOwner) {
        //  приложение ушло в фон (ProcessLifecycleOwner)
        scope.launch {
            val enabled = cloudPrefs.isEnabled()
            val dirty = cloudPrefs.isDirty()
            val token = cloudPrefs.getAccessTokenOrNull()

            if (enabled && dirty && !token.isNullOrBlank()) {
                scheduler.enqueueNow()
            }
        }
    }
}
