package com.example.avitosearcherv2.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.avitosearcherv2.MainActivity
import com.example.avitosearcherv2.R

object NotificationHelper {

    private const val CHANNEL_ID = "avito_new_items_channel"
    private const val CHANNEL_NAME = "Новые объявления"
    private const val CHANNEL_WARN_ID = "avito_warnings_channel"
    private const val CHANNEL_WARN_NAME = "Предупреждения"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // Main channel for new items
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Уведомления о новых объявлениях на Авито"
            }

            // Warning channel for blocks/errors
            val warnChannel = NotificationChannel(
                CHANNEL_WARN_ID,
                CHANNEL_WARN_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Предупреждения о блокировках и ошибках парсера"
            }

            manager.createNotificationChannel(channel)
            manager.createNotificationChannel(warnChannel)
        }
    }

    fun showNewItemsNotification(context: Context, queryTitle: String, newItemsCount: Int, firstItemUrl: String?) {
        val intent = if (firstItemUrl != null) {
            Intent(Intent.ACTION_VIEW, Uri.parse(firstItemUrl))
        } else {
            Intent(context, MainActivity::class.java)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            queryTitle.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_icon)
            .setContentTitle("🔔 Новые объявления: $queryTitle")
            .setContentText("Найдено $newItemsCount новых товаров!")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(queryTitle.hashCode(), builder.build())
    }

    /**
     * Show a warning notification when Avito blocks or limits access.
     */
    fun showBanNotification(context: Context, title: String, message: String) {
        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            title.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_WARN_ID)
            .setSmallIcon(R.drawable.ic_icon)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify("ban_${title.hashCode()}".hashCode(), builder.build())
    }
}
