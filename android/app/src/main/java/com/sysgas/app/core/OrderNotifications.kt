package com.sysgas.app.core

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sysgas.app.MainActivity
import com.sysgas.app.R
import com.sysgas.app.domain.model.Order
import com.sysgas.app.domain.model.OrderStatus

/** Notificaciones del estado del pedido ("Tu balón está en camino"). */
object OrderNotifications {
    private const val CHANNEL_ID = "pedidos"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(CHANNEL_ID, "Estado de mis pedidos", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Avisos cuando tu balón es confirmado, sale o llega a tu puerta."
        }
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    fun notifyStatus(context: Context, order: Order) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val (title, body) = when (order.status) {
            OrderStatus.CONFIRMED -> "Pedido confirmado" to "La distribuidora preparó tu balón de ${order.capacity.label}."
            OrderStatus.IN_TRANSIT -> "Tu balón está en camino" to
                (order.etaMinutes?.let { "Llega en unos $it minutos. Ten listo ${order.formattedTotal}." } ?: "Ten listo ${order.formattedTotal}.")
            OrderStatus.ARRIVING -> "El repartidor está en tu puerta" to "Verifica el peso antes de pagar."
            OrderStatus.DELIVERED -> "Pedido entregado" to "Gracias por pedir con SYSGAS."
            OrderStatus.CANCELLED -> "Pedido cancelado" to "Tu pedido ${order.ticketCode} fue cancelado."
            OrderStatus.PENDING -> return
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TRACKING, true)
        }
        val pending = PendingIntent.getActivity(
            context, order.id.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setColor(0xFF00795A.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(order.id.hashCode(), notification)
        } catch (_: SecurityException) {
            // El usuario quitó el permiso justo ahora: no hay nada que mostrar.
        }
    }
}
