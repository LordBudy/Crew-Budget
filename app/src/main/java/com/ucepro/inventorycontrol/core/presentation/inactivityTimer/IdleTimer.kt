package com.ucepro.inventorycontrol.core.presentation.inactivityTimer

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object IdleTimer {

    private const val TIMEOUT_MS = 40_000L  //время бездействия

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null

    private var onIdle: (() -> Unit)? = null

    fun start(onIdle: () -> Unit) {
        this.onIdle = onIdle
        reset()
    }

    fun reset() {
        job?.cancel()
        job = scope.launch {
            delay(TIMEOUT_MS)
            onIdle?.invoke()
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        onIdle = null
    }
}