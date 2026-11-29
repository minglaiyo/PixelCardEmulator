package io.github.realtvop.pixelcardemulator

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.nfc.NfcAdapter
import android.nfc.NfcManager
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.delete
import androidx.compose.foundation.text.input.insert
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlin.random.Random

private val UidSizes = listOf(4, 7, 10)
private const val MaxNameLength = 32
private const val NfcACascadeTag: Byte = 0x88.toByte()

/** Keeps the form from stretching across unfolded or landscape screens. */
private val FormMaxWidth = 560.dp

/** Adds a new card when [card] is null; otherwise shows that saved card so it can be changed or deleted. */
@Composable
fun CardEditorScreen(
    card: SavedCard?,
    onBack: () -> Unit,
    onSave: (name: String, uid: String) -> Unit,
    onDelete: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val name = rememberTextFieldState(card?.name.orEmpty())
    val typedUid = rememberTextFieldState(card?.uid.orEmpty())
    var uidSize by rememberSaveable { mutableIntStateOf(card?.uidSize ?: UidSizes.first()) }
    // A saved UID stays hidden until it is asked for; a new card starts shown. A hidden UID cannot be
    // typed into, so nothing is typed blind; scanning still replaces it without revealing it.
    var uidShown by rememberSaveable { mutableStateOf(card == null) }
    val uidInteraction = remember { MutableInteractionSource() }
    val uidFocused by uidInteraction.collectIsFocusedAsState()
    var scanning by rememberSaveable { mutableStateOf(false) }
    var scanError by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }

    // Null until the UID has as many bytes as the chosen size.
    val uid = typedUid.text.toString().takeIf { it.length == uidSize * 2 }

    NfcUidReader(
        enabled = scanning,
        onUid = { uidHex ->
            uidSize = uidHex.length / 2
            typedUid.edit { replace(0, length, uidHex) }
            // The filled-in form is the result, so the dialog closes on its own.
            scanning = false
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        },
        onError = { scanError = it },
    )

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .imePadding(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(if (card == null) R.string.add_card else R.string.edit_card),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                actions = {
                    if (card != null) {
                        IconButton(onClick = { confirmingDelete = true }) {
                            Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.delete_card))
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Button(
                    onClick = { uid?.let { onSave(name.text.toString().trim(), it) } },
                    modifier = Modifier
                        .widthIn(max = FormMaxWidth)
                        .fillMaxWidth()
                        .height(56.dp),
                    enabled = name.text.isNotBlank() && uid != null,
                ) {
                    Text(text = stringResource(if (card == null) R.string.add_card else R.string.save))
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Inside the bars, so the form never scrolls behind the save button.
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = FormMaxWidth)) {
                Spacer(Modifier.height(8.dp))
                ScanCardCard(
                    onClick = {
                        scanError = null
                        scanning = true
                    },
                )
                Spacer(Modifier.height(20.dp))
                TextDivider(text = stringResource(R.string.or_enter_uid_manually))
                Spacer(Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.card_details),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp),
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    state = name,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.name)) },
                    inputTransformation = InputTransformation.maxLength(MaxNameLength),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    lineLimits = TextFieldLineLimits.SingleLine,
                )

                Spacer(Modifier.height(24.dp))
                Text(
                    text = stringResource(R.string.uid_length),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp),
                )
                Spacer(Modifier.height(12.dp))
                UidSizeChoice(
                    selected = uidSize,
                    onSelect = { newSize ->
                        uidSize = newSize
                        typedUid.edit { if (length > newSize * 2) delete(newSize * 2, length) }
                    },
                )

                Spacer(Modifier.height(20.dp))
                OutlinedTextField(
                    state = typedUid,
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = !uidShown,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
                    label = { Text(stringResource(R.string.uid_hex)) },
                    trailingIcon = {
                        Row {
                            if (card == null) {
                                IconButton(
                                    onClick = {
                                        typedUid.setTextAndPlaceCursorAtEnd(generateRandomUid(uidSize))
                                        uidShown = true
                                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                    },
                                ) {
                                    Icon(
                                        painterResource(R.drawable.ic_dice),
                                        contentDescription = stringResource(R.string.generate_random_uid),
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    // Hiding a UID that is being typed also puts the keyboard away.
                                    if (uidShown && uidFocused) focusManager.clearFocus()
                                    uidShown = !uidShown
                                },
                            ) {
                                Icon(
                                    painterResource(if (uidShown) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                                    contentDescription = stringResource(if (uidShown) R.string.hide_uid else R.string.show_uid),
                                )
                            }
                        }
                    },
                    supportingText = {
                        Text(pluralStringResource(R.plurals.uid_progress, uidSize, typedUid.text.length / 2, uidSize))
                    },
                    inputTransformation = hexDigits(max = uidSize * 2),
                    outputTransformation = if (uidShown) BytePairs else MaskedBytePairs,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Done,
                    ),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    interactionSource = uidInteraction,
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (scanning) {
        ScanDialog(error = scanError, onDismiss = { scanning = false })
    }

    if (card != null && confirmingDelete) {
        DeleteCardDialog(
            name = card.name,
            onConfirm = {
                confirmingDelete = false
                onDelete()
            },
            onDismiss = { confirmingDelete = false },
        )
    }
}

/** The primary way to fill in a UID: one large, unmistakable target at the top of the form. */
@Composable
private fun ScanCardCard(onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_contactless),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.scan_a_card),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.scan_card_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** A labelled divider, following the same pattern used by native setup flows. */
@Composable
private fun TextDivider(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        HorizontalDivider(Modifier.weight(1f))
    }
}

/** Shared by the editor and the card list, so deleting always asks first. */
@Composable
internal fun DeleteCardDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(painterResource(R.drawable.ic_info), contentDescription = null) },
        title = { Text(stringResource(R.string.delete_card_title, name)) },
        text = { Text(stringResource(R.string.delete_card_message)) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(stringResource(R.string.delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

/** A standard segmented control for the UID size, which sets how many digits the UID field takes. */
@Composable
private fun UidSizeChoice(
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        UidSizes.forEachIndexed { index, size ->
            SegmentedButton(
                selected = size == selected,
                onClick = { onSelect(size) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = UidSizes.size),
            ) {
                Text(pluralStringResource(R.plurals.bytes, size, size), maxLines = 1)
            }
        }
    }
}

/** Shown while waiting for an NFC card. The read UID is never displayed here. */
@Composable
private fun ScanDialog(
    error: String?,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(painterResource(R.drawable.ic_contactless), contentDescription = null) },
        title = { Text(stringResource(R.string.scan_card)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = error ?: stringResource(R.string.scan_instruction),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    color = if (error == null) Color.Unspecified else MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
                if (error == null) {
                    Spacer(Modifier.height(24.dp))
                    CircularProgressIndicator()
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

/** Enables Android's NFC-A reader mode only while [enabled]. */
@Composable
private fun NfcUidReader(
    enabled: Boolean,
    onUid: (String) -> Unit,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val adapter = remember(context) { context.getSystemService(NfcManager::class.java)?.defaultAdapter }
    val unavailableMessage = stringResource(R.string.nfc_unavailable)
    val disabledMessage = stringResource(R.string.nfc_disabled)
    val invalidUidMessage = stringResource(R.string.unsupported_uid_length)

    DisposableEffect(enabled, activity, adapter) {
        if (!enabled) return@DisposableEffect onDispose {}
        if (activity == null || adapter == null) {
            onError(unavailableMessage)
            return@DisposableEffect onDispose {}
        }
        if (!adapter.isEnabled) {
            onError(disabledMessage)
            return@DisposableEffect onDispose {}
        }

        val callback = NfcAdapter.ReaderCallback { tag ->
            val uid = tag.id
            activity.runOnUiThread {
                if (uid.size in SupportedUidSizes) onUid(uid.toHex()) else onError(invalidUidMessage)
            }
        }
        adapter.enableReaderMode(
            activity,
            callback,
            NfcAdapter.FLAG_READER_NFC_A or
                NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK or
                NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS,
            null,
        )
        onDispose { runCatching { adapter.disableReaderMode(activity) } }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun generateRandomUid(size: Int): String {
    val bytes = ByteArray(size)
    // NFC-A reserves the cascade tag in UID0 for 4-byte UIDs and UID3 for longer UIDs.
    val cascadeTagIndex = if (size == 4) 0 else 3
    do {
        Random.nextBytes(bytes)
    } while (bytes[cascadeTagIndex] == NfcACascadeTag)
    return bytes.toHex()
}

/** Keeps only hex digits, so a pasted "04:A2:24" still works, uppercased and capped at [max] digits. */
private fun hexDigits(max: Int) = InputTransformation {
    val typed = asCharSequence().toString()
    val hex = typed.toHex().take(max)
    if (hex != typed) {
        // Replacing the text moves the cursor to the end, so put it back where the user was editing.
        val cursor = typed.take(selection.end).toHex().length.coerceAtMost(hex.length)
        replace(0, length, hex)
        selection = TextRange(cursor)
    }
}

private fun String.toHex() = uppercase().filter { it in "0123456789ABCDEF" }

/** Displays the digits as space-separated bytes without changing the stored text. */
private val BytePairs = OutputTransformation { spaceBytes() }

/** Like [BytePairs], with every digit masked, so the size still shows but the value does not. */
private val MaskedBytePairs = OutputTransformation {
    // One character at a time, so positions in the masked text still map to the real digits.
    for (index in 0 until length) replace(index, index + 1, "•")
    spaceBytes()
}

private fun TextFieldBuffer.spaceBytes() {
    for (index in (length - 1) / 2 * 2 downTo 2 step 2) insert(index, " ")
}

@PreviewLightDark
@Composable
private fun AddCardPreview() {
    PixelCardTheme {
        CardEditorScreen(card = null, onBack = {}, onSave = { _, _ -> }, onDelete = {})
    }
}

@PreviewLightDark
@Composable
private fun EditCardPreview() {
    PixelCardTheme {
        CardEditorScreen(card = MockCards[1], onBack = {}, onSave = { _, _ -> }, onDelete = {})
    }
}
