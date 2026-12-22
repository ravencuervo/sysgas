package com.sysgas.app

import android.app.Application
import com.sysgas.app.core.AppContainer
import com.sysgas.app.core.OrderNotifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SysgasApp : Application() {

    /** Vive mientras viva el proceso de la app. */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        AppContainer.init(this)
        OrderNotifications.createChannel(this)
        // Cuando un pedido cambia de estado (por Realtime o por consulta), avisar al cliente.
        appScope.launch {
            AppContainer.orderRepository.statusChanges.collect { order ->
                OrderNotifications.notifyStatus(this@SysgasApp, order)
            }
        }
    }
}
