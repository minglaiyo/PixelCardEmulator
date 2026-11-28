package io.github.realtvop.pixelcardemulator

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp

/** Opened from the overflow menu so that people can star the project. */
private const val GitHubRepoUrl = "https://github.com/realtvop/PixelCardEmulator"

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

    Scaffold(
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
        floatingActionButton = {
            if (managementEnabled) {
                FloatingActionButton(onClick = onAddCard) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.add_card))
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // The current emulation state, as one standard list row.
            EmulationStatusRow(
                activeCard = cards.find { it.id == activeId },
                busy = busyCardId != null,
                modifier = Modifier.fillMaxWidth(),
            )
            if (cards.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.card_tip),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .selectableGroup(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    items(cards, key = { it.id }) { card ->
                        CardRow(
                            card = card,
                            active = card.id == activeId,
                            busy = card.id == busyCardId,
                            isDefault = card.id == defaultId,
                            onToggleActive = { onToggleActive(card.id) },
                            onToggleDefault = { onToggleDefault(card.id) },
                            onEdit = { onEditCard(card.id) },
                            onDelete = { onDelete(card.id) },
                            onAddToHomeScreen = { onAddToHomeScreen(card) },
                            rowMenuEnabled = managementEnabled,
                        )
                    }
                }
            }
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

/** The emulation state at a glance: which card is live, or that nothing is emulated right now. */
@Composable
private fun EmulationStatusRow(
    activeCard: SavedCard?,
    busy: Boolean,
    modifier: Modifier = Modifier,
) {
    ListItem(
        modifier = modifier,
        headlineContent = {
            Text(
                activeCard
                    ?.let { stringResource(R.string.emulation_on, it.name) }
                    ?: stringResource(R.string.emulation_off),
            )
        },
        supportingContent = { Text(stringResource(R.string.emulation_hint)) },
        leadingContent = {
            Icon(painterResource(R.drawable.ic_contactless), contentDescription = null)
        },
        trailingContent = {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 3.dp,
                )
            }
        },
    )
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
 * One card as a standard list row. Tap toggles active. The default toggle, Edit, Delete and
 * "Add to home screen" live in the overflow menu. The UID stays masked: only the first and last
 * byte are shown, and the default card shows its "Default" marker instead.
 */
@Composable
private fun CardRow(
    card: SavedCard,
    active: Boolean,
    busy: Boolean,
    isDefault: Boolean,
    onToggleActive: () -> Unit,
    onToggleDefault: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddToHomeScreen: () -> Unit,
    rowMenuEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }

    ListItem(
        modifier = modifier
            .fillMaxWidth()
            .selectable(
                selected = active,
                onClick = onToggleActive,
                role = Role.RadioButton,
            ),
        headlineContent = {
            Text(
                text = card.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            if (isDefault) {
                Text(stringResource(R.string.default_card))
            } else {
                Text(maskedUid(card.uid))
            }
        },
        leadingContent = {
            Icon(painterResource(R.drawable.ic_contactless), contentDescription = null)
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 3.dp,
                    )
                } else {
                    RadioButton(selected = active, onClick = null)
                }
                if (rowMenuEnabled) {
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.more_options))
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.default_card)) },
                                onClick = {
                                    menuOpen = false
                                    onToggleDefault()
                                },
                                trailingIcon = {
                                    if (isDefault) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = stringResource(R.string.enabled),
                                        )
                                    }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.edit)) },
                                onClick = {
                                    menuOpen = false
                                    onEdit()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.delete_card)) },
                                onClick = {
                                    menuOpen = false
                                    onDelete()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.add_to_home_screen)) },
                                onClick = {
                                    menuOpen = false
                                    onAddToHomeScreen()
                                },
                            )
                        }
                    }
                }
            }
        },
    )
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
