package io.github.realtvop.pixelcardemulator

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp

/** Opened from the overflow menu so that people can star the project. */
private const val GitHubRepoUrl = "https://github.com/realtvop/PixelCardEmulator"

/** Corners of the grouped list: large on the outside of the group, small between rows. */
private val GroupOuterCorner = 20.dp
private val GroupInnerCorner = 4.dp

/** Keeps rows readable on unfolded and landscape screens. */
private val ListMaxWidth = 640.dp

@Composable
fun CardListScreen(
    cards: List<SavedCard>,
    activeId: String?,
    busyCardId: String? = null,
    defaultId: String?,
    onToggleActive: (String) -> Unit,
    onToggleDefault: (String) -> Unit,
    onAddCard: () -> Unit,
    onEditCard: (String) -> Unit,
    forceRaw: Boolean = false,
    onToggleForceRaw: () -> Unit = {},
    restartDiscoveryAfterSwitch: Boolean = true,
    onToggleRestartDiscoveryAfterSwitch: () -> Unit = {},
    language: AppLanguage = AppLanguage.SystemDefault,
    onLanguageSelected: (AppLanguage) -> Unit = {},
    showPermissionBanner: Boolean = false,
    onPermissionBannerClick: () -> Unit = {},
    automaticPickerEnabled: Boolean = false,
    onAutomaticPickerClick: () -> Unit = {},
    updateVersion: String? = null,
    onSkipUpdate: () -> Unit = {},
    managementEnabled: Boolean = true,
    onDelete: (String) -> Unit = {},
    onAddToHomeScreen: (SavedCard) -> Unit = {},
) {
    var appMenuOpen by remember { mutableStateOf(false) }
    var languageDialogOpen by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    var menuCardId by remember { mutableStateOf<String?>(null) }
    var deleteCardId by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        floatingActionButton = {
            if (managementEnabled && cards.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = onAddCard,
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.add_card)) },
                )
            }
        },
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(stringResource(R.string.cards)) },
                    actions = {
                        if (managementEnabled) {
                            Box {
                                IconButton(onClick = { appMenuOpen = true }) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.more_options))
                                }
                                DropdownMenu(expanded = appMenuOpen, onDismissRequest = { appMenuOpen = false }) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.automatic_card_picker)) },
                                        onClick = {
                                            appMenuOpen = false
                                            onAutomaticPickerClick()
                                        },
                                        trailingIcon = {
                                            if (automaticPickerEnabled) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = stringResource(R.string.enabled),
                                                )
                                            } else {
                                                Text(
                                                    stringResource(R.string.set_up),
                                                    style = MaterialTheme.typography.labelLarge,
                                                )
                                            }
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.raw_nci_mode)) },
                                        onClick = {
                                            appMenuOpen = false
                                            onToggleForceRaw()
                                        },
                                        trailingIcon = {
                                            if (forceRaw) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = stringResource(R.string.enabled),
                                                )
                                            }
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.brief_disconnect_on_card_switch)) },
                                        onClick = {
                                            appMenuOpen = false
                                            onToggleRestartDiscoveryAfterSwitch()
                                        },
                                        trailingIcon = {
                                            if (restartDiscoveryAfterSwitch) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = stringResource(R.string.enabled),
                                                )
                                            }
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.language)) },
                                        trailingIcon = {
                                            Text(
                                                stringResource(language.label),
                                                style = MaterialTheme.typography.labelLarge,
                                            )
                                        },
                                        onClick = {
                                            appMenuOpen = false
                                            languageDialogOpen = true
                                        },
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.star_on_github)) },
                                        onClick = {
                                            appMenuOpen = false
                                            uriHandler.openUri(GitHubRepoUrl)
                                        },
                                    )
                                }
                            }
                        }
                    },
                )
                if (showPermissionBanner) {
                    PermissionBanner(onClick = onPermissionBannerClick)
                }
                if (updateVersion != null) {
                    UpdateBanner(
                        version = updateVersion,
                        onDownload = { uriHandler.openUri(LatestReleaseUrl) },
                        onSkip = onSkipUpdate,
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (cards.isEmpty()) {
                EmptyWalletState(
                    onAddCard = onAddCard,
                    managementEnabled = managementEnabled,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = ListMaxWidth)
                        .fillMaxSize(),
                    // Bottom room so the add button never covers the last row's menu.
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = if (managementEnabled) 96.dp else 16.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    item(key = "status") {
                        val activeName = cards.find { it.id == activeId }?.name
                        Text(
                            text = activeName
                                ?.let { stringResource(R.string.emulation_on, it) }
                                ?: stringResource(R.string.emulation_off),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (activeName != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 10.dp)
                                .semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                    itemsIndexed(cards, key = { _, card -> card.id }) { index, card ->
                        val top = if (index == 0) GroupOuterCorner else GroupInnerCorner
                        val bottom = if (index == cards.lastIndex) GroupOuterCorner else GroupInnerCorner
                        CardRow(
                            card = card,
                            active = card.id == activeId,
                            busy = card.id == busyCardId,
                            isDefault = card.id == defaultId,
                            onToggleActive = { onToggleActive(card.id) },
                            onOpenMenu = { menuCardId = card.id },
                            managementEnabled = managementEnabled,
                            modifier = Modifier.clip(RoundedCornerShape(top, top, bottom, bottom)),
                        )
                    }
                }
            }
        }
    }

    if (managementEnabled) {
        cards.find { it.id == menuCardId }?.let { card ->
            CardActionsSheet(
                card = card,
                isDefault = card.id == defaultId,
                onDismiss = { menuCardId = null },
                onToggleDefault = { onToggleDefault(card.id) },
                onEdit = { onEditCard(card.id) },
                onAddToHomeScreen = { onAddToHomeScreen(card) },
                onDelete = { deleteCardId = card.id },
            )
        }
        cards.find { it.id == deleteCardId }?.let { card ->
            DeleteCardDialog(
                name = card.name,
                onConfirm = {
                    deleteCardId = null
                    onDelete(card.id)
                },
                onDismiss = { deleteCardId = null },
            )
        }
    }

    if (languageDialogOpen) {
        LanguageDialog(
            selected = language,
            onSelect = {
                languageDialogOpen = false
                onLanguageSelected(it)
            },
            onDismiss = { languageDialogOpen = false },
        )
    }
}

/** No cards yet: the tip and, outside the lock-screen picker, the add button. */
@Composable
private fun EmptyWalletState(
    onAddCard: () -> Unit,
    managementEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painterResource(R.drawable.ic_contactless),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.card_tip),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (managementEnabled) {
            Spacer(Modifier.height(24.dp))
            Button(onClick = onAddCard) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                )
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.add_card))
            }
        }
    }
}

@Composable
private fun PermissionBanner(onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        leadingContent = {
            Icon(painterResource(R.drawable.ic_contactless), contentDescription = null)
        },
        trailingContent = {
            TextButton(onClick = onClick) { Text(stringResource(R.string.set_up)) }
        },
        shapes = ListItemDefaults.shapes(shape = MaterialTheme.shapes.large),
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            leadingContentColor = MaterialTheme.colorScheme.onErrorContainer,
            trailingContentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Text(stringResource(R.string.permission_required))
    }
}

/** Download opens the release page in the browser. Closing it skips this version, so it only returns for a newer one. */
@Composable
private fun UpdateBanner(version: String, onDownload: () -> Unit, onSkip: () -> Unit) {
    ListItem(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        leadingContent = {
            Icon(painterResource(R.drawable.ic_download), contentDescription = null)
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDownload) { Text(stringResource(R.string.download)) }
                IconButton(onClick = onSkip) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.skip_this_version))
                }
            }
        },
        shapes = ListItemDefaults.shapes(shape = MaterialTheme.shapes.large),
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            leadingContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            trailingContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Text(stringResource(R.string.update_available, version))
    }
}

/** Choosing a language applies it straight away, which is why there is no confirm button. */
@Composable
private fun LanguageDialog(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.language)) },
        text = {
            Column(Modifier.selectableGroup()) {
                AppLanguage.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .selectable(
                                selected = option == selected,
                                onClick = { onSelect(option) },
                                role = Role.RadioButton,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = option == selected, onClick = null)
                        Text(stringResource(option.label), modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/**
 * One card in the grouped list. In the app, tapping the row turns emulation of that card on or
 * off, so it shows a switch. The lock-screen picker can only select, so it shows a check mark.
 */
@Composable
private fun CardRow(
    card: SavedCard,
    active: Boolean,
    busy: Boolean,
    isDefault: Boolean,
    onToggleActive: () -> Unit,
    onOpenMenu: () -> Unit,
    managementEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val content = if (active) colors.onSecondaryContainer else colors.onSurface
    val secondary = if (active) colors.onSecondaryContainer else colors.onSurfaceVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(if (active) colors.secondaryContainer else colors.surfaceContainer),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The menu button sits outside this area, so it is a separate target for touch and TalkBack.
        Row(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (managementEnabled) {
                        Modifier.toggleable(value = active, role = Role.Switch, onValueChange = { onToggleActive() })
                    } else {
                        Modifier.selectable(selected = active, role = Role.RadioButton, onClick = onToggleActive)
                    },
                )
                .heightIn(min = 72.dp)
                .padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_contactless), contentDescription = null, tint = secondary)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = card.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = maskedUid(card.uid),
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondary,
                )
                if (isDefault) {
                    Text(
                        text = stringResource(R.string.default_card),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) content else colors.primary,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Box(Modifier.width(52.dp), contentAlignment = Alignment.Center) {
                when {
                    busy -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                    managementEnabled -> Switch(checked = active, onCheckedChange = null)
                    active -> Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.active), tint = content)
                }
            }
        }
        if (managementEnabled) {
            IconButton(onClick = onOpenMenu, modifier = Modifier.padding(end = 4.dp)) {
                Icon(
                    Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.more_options),
                    tint = secondary,
                )
            }
        }
    }
}

/** Everything that can be done with one card, besides switching it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CardActionsSheet(
    card: SavedCard,
    isDefault: Boolean,
    onDismiss: () -> Unit,
    onToggleDefault: () -> Unit,
    onEdit: () -> Unit,
    onAddToHomeScreen: () -> Unit,
    onDelete: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(bottom = 8.dp),
        ) {
            Column(Modifier.padding(horizontal = 24.dp)) {
                Text(
                    card.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    maskedUid(card.uid),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HorizontalDivider(Modifier.padding(top = 16.dp, bottom = 8.dp))
            fun then(action: () -> Unit): () -> Unit = {
                onDismiss()
                action()
            }
            SheetAction(
                icon = Icons.Rounded.Star,
                label = stringResource(if (isDefault) R.string.unset_default else R.string.set_as_default),
                onClick = then(onToggleDefault),
            )
            SheetAction(Icons.Rounded.Edit, stringResource(R.string.edit), then(onEdit))
            SheetAction(Icons.Rounded.Home, stringResource(R.string.add_to_home_screen), then(onAddToHomeScreen))
            SheetAction(
                icon = Icons.Rounded.Delete,
                label = stringResource(R.string.delete_card),
                onClick = then(onDelete),
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun SheetAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = color)
        Spacer(Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = color)
    }
}

/** Shows the first and last byte of a UID, masking the middle, so the value stays private in the list. */
private fun maskedUid(uid: String): String {
    val bytes = uid.chunked(2)
    if (bytes.size <= 2) return bytes.joinToString(" ") { "••" }
    return bytes.mapIndexed { index, byte ->
        if (index == 0 || index == bytes.lastIndex) byte else "••"
    }.joinToString(" ")
}

@PreviewLightDark
@Composable
private fun CardListScreenPreview() {
    PixelCardTheme {
        CardListScreen(
            cards = MockCards,
            activeId = MockCards[0].id,
            defaultId = MockCards[1].id,
            onToggleActive = {},
            onToggleDefault = {},
            onAddCard = {},
            onEditCard = {},
            forceRaw = false,
            onToggleForceRaw = {},
            language = AppLanguage.SystemDefault,
            onLanguageSelected = {},
            showPermissionBanner = true,
            onPermissionBannerClick = {},
            updateVersion = "0.2.0",
        )
    }
}

@PreviewLightDark
@Composable
private fun EmptyCardListScreenPreview() {
    PixelCardTheme {
        CardListScreen(
            cards = emptyList(),
            activeId = null,
            defaultId = null,
            onToggleActive = {},
            onToggleDefault = {},
            onAddCard = {},
            onEditCard = {},
            forceRaw = false,
            onToggleForceRaw = {},
            language = AppLanguage.SystemDefault,
            onLanguageSelected = {},
            showPermissionBanner = false,
            onPermissionBannerClick = {},
        )
    }
}
