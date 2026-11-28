package io.github.realtvop.pixelcardemulator

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon

/**
 * Launcher shortcuts that activate a card without opening the app. Both kinds point at
 * [CardShortcutReceiver] with [ActionActivateCard] and the card id.
 *
 * Pinned shortcuts are created from the card overflow menu ("Add to home screen"); dynamic
 * shortcuts are the launcher long-press list, rebuilt whenever the card catalog changes.
 */
object CardShortcuts {
    const val ActionActivateCard = "io.github.realtvop.pixelcardemulator.action.ACTIVATE_CARD"
    const val ExtraCardId = "card_id"

    /** The launcher long-press list is short, so only the first few cards fit. */
    private const val MaxDynamicShortcuts = 4

    /** Explicit intent for the receiver that toggles one card. */
    fun activationIntent(context: Context, cardId: String): Intent =
        Intent(context, CardShortcutReceiver::class.java).apply {
            action = ActionActivateCard
            putExtra(ExtraCardId, cardId)
        }

    /**
     * Rebuilds the launcher long-press shortcuts: the default card first, then the rest in list
     * order. Replaces the whole list, so deleted cards drop out too. Safe to call after any card
     * change; an empty catalog clears the list.
     */
    fun refresh(context: Context) {
        val manager = context.getSystemService(ShortcutManager::class.java) ?: return
        val store = CardStore(context.applicationContext)
        val cards = store.loadCards()
        val defaultId = store.loadDefaultCardId()
        val ordered = (cards.find { it.id == defaultId }?.let { listOf(it) } ?: emptyList()) +
            cards.filter { it.id != defaultId }
        val shortcuts = ordered.take(MaxDynamicShortcuts).map { card ->
            ShortcutInfo.Builder(context, shortcutId(card.id))
                .setShortLabel(card.name)
                .setIcon(Icon.createWithResource(context, R.drawable.ic_contactless))
                .setIntent(activationIntent(context, card.id))
                .build()
        }
        runCatching { manager.setDynamicShortcuts(shortcuts) }
    }

    /**
     * Asks the launcher to pin one card to the home screen. Returns false when the launcher
     * does not support pinned shortcuts; the caller shows the "not supported" hint then.
     * The callback intent is null: the system shows its own confirmation UI.
     */
    fun requestPin(context: Context, card: SavedCard): Boolean {
        val manager = context.getSystemService(ShortcutManager::class.java) ?: return false
        if (!manager.isRequestPinShortcutSupported) return false
        val info = ShortcutInfo.Builder(context, shortcutId(card.id))
            .setShortLabel(card.name)
            .setIcon(Icon.createWithResource(context, R.drawable.ic_contactless))
            .setIntent(activationIntent(context, card.id))
            .build()
        return runCatching { manager.requestPinShortcut(info, null) }.getOrDefault(false)
    }

    private fun shortcutId(cardId: String) = "card_$cardId"
}
