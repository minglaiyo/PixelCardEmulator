package io.github.realtvop.pixelcardemulator

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.nfc.NfcAdapter
import android.nfc.NfcManager
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * The quick settings tile, so cards can be switched straight from the control center. A tap turns
 * emulation off when a card is active, and otherwise activates the default card, or the first one.
 *
 * The tile shares persistence with the app through [CardStore] and [NfcEmulationCoordinator], so
 * state stays in sync whichever side changed it last; the app asks this service for a refresh via
 * [requestUpdate] after every switch it makes itself.
 */
class EmulationTileService : TileService() {
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val busy = AtomicBoolean(false)

    override fun onStartListening() = runInBackground(::refreshTile)

    override fun onClick() {
        if (!busy.compareAndSet(false, true)) return
        runInBackground { toggle() }
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun runInBackground(block: () -> Unit) {
        executor.execute {
            try {
                block()
            } catch (error: Throwable) {
                reportError(error.message ?: getString(R.string.nfc_operation_failed))
            } finally {
                busy.set(false)
            }
        }
    }

    /** Redraws the tile from the persisted state, without touching the NFC controller. */
    private fun refreshTile() {
        val store = CardStore(applicationContext)
        updateTile(
            state = tileState(
                permissionGranted = hasSecureSettingsPermission(),
                nfcEnabled = isNfcEnabled(),
                cards = store.loadCards(),
                activeCardId = store.loadActiveCardId(),
            ),
            subtitle = tileSubtitle(store),
        )
    }

    private fun toggle() {
        val context = applicationContext
        val store = CardStore(context)
        val cards = store.loadCards()
        val activeId = store.loadActiveCardId()

        val coordinator = NfcEmulationCoordinator(context)
        if (activeId != null) {
            coordinator.deactivate()
            store.saveActiveCardId(null)
            refreshTile()
            return
        }

        val card = cards.find { it.id == store.loadDefaultCardId() } ?: cards.firstOrNull()
        if (card == null) {
            refreshTile()
            return
        }
        coordinator.activate(card.uid.hexToBytes())
        store.saveActiveCardId(card.id)
        refreshTile()
    }

    private fun tileState(
        permissionGranted: Boolean,
        nfcEnabled: Boolean,
        cards: List<SavedCard>,
        activeCardId: String?,
    ): Int = when {
        !permissionGranted || !nfcEnabled || cards.isEmpty() -> Tile.STATE_UNAVAILABLE
        cards.any { it.id == activeCardId } -> Tile.STATE_ACTIVE
        else -> Tile.STATE_INACTIVE
    }

    private fun tileSubtitle(store: CardStore): String {
        val cards = store.loadCards()
        val active = cards.find { it.id == store.loadActiveCardId() }
        return when {
            active != null -> active.name
            cards.isEmpty() -> getString(R.string.tile_no_cards)
            else -> getString(R.string.tile_subtitle_off)
        }
    }

    private fun hasSecureSettingsPermission(): Boolean =
        applicationContext.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED

    private fun isNfcEnabled(): Boolean =
        applicationContext.getSystemService(NfcManager::class.java)?.defaultAdapter?.isEnabled == true

    private fun updateTile(state: Int, subtitle: String) {
        val tile = qsTile ?: return
        mainHandler.post {
            tile.state = state
            tile.subtitle = subtitle
            tile.updateTile()
        }
    }

    /** The tile has no UI to show errors in, so failures surface as a notification instead. */
    private fun reportError(message: String) {
        val context = applicationContext
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                ErrorChannelId,
                getString(R.string.tile_notification_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = getString(R.string.tile_notification_channel_description) },
        )
        if (!manager.areNotificationsEnabled()) return

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = Notification.Builder(context, ErrorChannelId)
            .setSmallIcon(R.drawable.ic_contactless)
            .setContentTitle(getString(R.string.tile_error_title))
            .setContentText(message)
            .setStyle(Notification.BigTextStyle().bigText(message))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(ErrorNotificationId, notification) }
    }

    companion object {
        private const val ErrorChannelId = "emulation_tile_errors"
        private const val ErrorNotificationId = 1

        /** Asks the system to re-read the tile state, e.g. after the app switched cards itself. */
        fun requestUpdate(context: Context) {
            runCatching {
                TileService.requestListeningState(
                    context,
                    ComponentName(context, EmulationTileService::class.java),
                )
            }
        }
    }
}
