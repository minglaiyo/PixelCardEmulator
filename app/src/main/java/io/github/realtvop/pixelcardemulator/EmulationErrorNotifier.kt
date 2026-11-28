package io.github.realtvop.pixelcardemulator

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

private const val EmulationErrorChannelId = "emulation_tile_errors"
private const val EmulationErrorNotificationId = 1

/**
 * Shows an emulation failure as a notification, for entry points with no UI of their own
 * (the quick settings tile, the card shortcut receiver). Reuses the tile's channel, so there
 * is a single stream of emulation errors.
 */
internal fun reportEmulationError(context: Context, message: String) {
    val manager = context.getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(
        NotificationChannel(
            EmulationErrorChannelId,
            context.getString(R.string.tile_notification_channel),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = context.getString(R.string.tile_notification_channel_description) },
    )
    if (!manager.areNotificationsEnabled()) return

    val openApp = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
    val notification = Notification.Builder(context, EmulationErrorChannelId)
        .setSmallIcon(R.drawable.ic_contactless)
        .setContentTitle(context.getString(R.string.tile_error_title))
        .setContentText(message)
        .setStyle(Notification.BigTextStyle().bigText(message))
        .setContentIntent(openApp)
        .setAutoCancel(true)
        .build()
    runCatching { manager.notify(EmulationErrorNotificationId, notification) }
}
