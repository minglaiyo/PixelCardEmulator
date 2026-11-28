package io.github.realtvop.pixelcardemulator

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** Opened from the overflow menu so that people can star the project. */
private const val GitHubRepoUrl = "https://github.com/realtvop/PixelCardEmulator"

/** A real payment card is 85.6 x 53.98 mm, a 1.586 aspect ratio. */
private val CardAspectRatio = 1.586f

/** Wallet card corner radius. */
private val WalletCardCornerRadius = 16.dp

/** Side inset of the carousel, so the next card peeks in at the edge. */
private val CarouselSidePadding = 32.dp

/** Gap between two cards in the carousel. */
private val CarouselPageSpacing = 12.dp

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
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (cards.isEmpty()) {
                EmptyWalletState(
                    onAddCard = onAddCard,
                    managementEnabled = managementEnabled,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                // The wallet carousel stays pinned at the top; the full list scrolls beneath it.
                WalletCarousel(
                    cards = cards,
                    activeId = activeId,
                    busyCardId = busyCardId,
                    defaultId = defaultId,
                    onToggleActive = onToggleActive,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (managementEnabled) {
                    FilledTonalButton(
                        onClick = onAddCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                        Text(stringResource(R.string.add_card))
                    }
                }
                Text(
                    text = stringResource(R.string.all_cards),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 4.dp),
                )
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

/**
 * Google Wallet style card carousel: the current card is centered and large, the next card
 * peeks in at the edge. Swiping only browses — activation is a hardware operation, so it
 * never happens from a swipe. Tapping the centered card toggles it; tapping a neighbour
 * brings that card into the center.
 */
@Composable
private fun WalletCarousel(
    cards: List<SavedCard>,
    activeId: String?,
    busyCardId: String?,
    defaultId: String?,
    onToggleActive: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeIndex = cards.indexOfFirst { it.id == activeId }
    val defaultIndex = cards.indexOfFirst { it.id == defaultId }
    val initialPage = when {
        activeIndex >= 0 -> activeIndex
        defaultIndex >= 0 -> defaultIndex
        else -> 0
    }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { cards.size })
    val scope = rememberCoroutineScope()

    // Follow the active card when it changes elsewhere (list row, tile, picker).
    LaunchedEffect(activeId) {
        if (activeIndex >= 0 && activeIndex != pagerState.currentPage) {
            pagerState.animateScrollToPage(activeIndex)
        }
    }
    // A delete can leave the pager past the last page; pull it back.
    LaunchedEffect(cards.size) {
        if (cards.isNotEmpty() && pagerState.currentPage >= cards.size) {
            pagerState.scrollToPage(cards.size - 1)
        }
    }

    Column(modifier = modifier) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = CarouselSidePadding),
            pageSpacing = CarouselPageSpacing,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val card = cards[page]
            WalletCardFace(
                card = card,
                active = card.id == activeId,
                busy = card.id == busyCardId,
                isDefault = card.id == defaultId,
                onClick = {
                    if (page == pagerState.currentPage) {
                        onToggleActive(card.id)
                    } else {
                        scope.launch { pagerState.animateScrollToPage(page) }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        // Page indicator dots.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(cards.size) { index ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .size(if (index == pagerState.currentPage) 8.dp else 6.dp)
                        .clip(CircleShape)
                        .background(
                            if (index == pagerState.currentPage) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                        ),
                )
            }
        }
        // Which card is live right now; the pager itself only browses.
        val activeCard = cards.find { it.id == activeId }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (busyCardId != null) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = activeCard
                    ?.let { stringResource(R.string.emulation_on, it.name) }
                    ?: stringResource(R.string.emulation_off),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** One card as a wallet card face: name large, masked UID below, NFC icon and badges on top. */
@Composable
private fun WalletCardFace(
    card: SavedCard,
    active: Boolean,
    busy: Boolean,
    isDefault: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .aspectRatio(CardAspectRatio)
            .clip(RoundedCornerShape(WalletCardCornerRadius))
            .background(if (active) colorScheme.primaryContainer else colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(20.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(R.drawable.ic_contactless),
                    contentDescription = null,
                    tint = if (active) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = if (active) colorScheme.onPrimaryContainer else colorScheme.primary,
                        )
                    }
                    if (isDefault) {
                        Icon(
                            Icons.Rounded.Star,
                            contentDescription = stringResource(R.string.default_card),
                            tint = if (active) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    if (active) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.active),
                            tint = colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            Column {
                Text(
                    text = card.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (active) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = maskedUid(card.uid),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    color = if (active) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** No cards yet: an empty wallet card slot, the existing tip, and the add button. */
@Composable
private fun EmptyWalletState(
    onAddCard: () -> Unit,
    managementEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(CardAspectRatio)
                .clip(RoundedCornerShape(WalletCardCornerRadius))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .then(if (managementEnabled) Modifier.clickable(onClick = onAddCard) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_contactless),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(48.dp),
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.card_tip),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (managementEnabled) {
            Spacer(Modifier.height(16.dp))
            FilledTonalButton(
                onClick = onAddCard,
                modifier = Modifier.fillMaxWidth(),
            ) {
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
