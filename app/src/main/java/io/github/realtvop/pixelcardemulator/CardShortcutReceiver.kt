package io.github.realtvop.pixelcardemulator

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.nfc.NfcManager
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Activates one card straight from a launcher shortcut, without opening the app. Same toggle
 * semantics as the quick settings tile: tapping the active card stops emulation, tapping any
 * other card activates it. Failures surface as the shared emulation-error notification, and
 * successes as a short toast.
 *
 * The receiver only answers explicit intents (see the manifest: exported=false, no filter).
 * Work runs on a shared background thread; [goAsync] keeps the broadcast alive until it finishes.
 */
class CardShortcutReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != CardShortcuts.ActionActivateCard) return
        val cardId = intent.getStringExtra(CardShortcuts.ExtraCardId) ?: return
        if (!busy.compareAndSet(false, true)) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        executor.execute {
            try {
                toggle(appContext, cardId)
            } catch (error: Throwable) {
                reportEmulationError(appContext, error.message ?: appContext.getString(R.string.nfc_operation_failed))
            } finally {
                busy.set(false)
                pendingResult.finish()
            }
        }
    }

    private fun toggle(context: Context, cardId: String) {
        val store = CardStore(context)
        val coordinator = NfcEmulationCoordinator(context)
        val activeId = store.loadActiveCardId()
        if (activeId == cardId) {
            coordinator.deactivate()
            store.saveActiveCardId(null)
            toast(context, context.getString(R.string.shortcut_emulation_stopped))
        } else {
            val card = store.loadCards().find { it.id == cardId }
                ?: throw NfcEmulationException(context.getString(R.string.nfc_operation_failed))
            if (!hasSecureSettingsPermission(context)) {
                throw NfcEmulationException(context.getString(R.string.permission_required))
            }
            if (!isNfcEnabled(context)) {
                throw NfcEmulationException(context.getString(R.string.nfc_turn_on_to_activate))
            }
            if (!coordinator.isSupported) {
                throw NfcEmulationException(context.getString(R.string.uid_emulation_unsupported))
            }
            coordinator.activate(card.uid.hexToBytes())
            store.saveActiveCardId(card.id)
            toast(context, context.getString(R.string.shortcut_activated, card.name))
        }
        EmulationTileService.requestUpdate(context)
    }

    private fun toast(context: Context, message: String) {
        mainHandler.post {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun hasSecureSettingsPermission(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED

    private fun isNfcEnabled(context: Context): Boolean =
        context.getSystemService(NfcManager::class.java)?.defaultAdapter?.isEnabled == true

    companion object {
        private val executor: ExecutorService = Executors.newSingleThreadExecutor()
        private val mainHandler = Handler(Looper.getMainLooper())
        private val busy = AtomicBoolean(false)
    }
}
