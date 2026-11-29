package io.github.realtvop.pixelcardemulator

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch

/** Corners of the grouped list: large on the outside of the group, small between rows. */
private val GroupOuterCorner = 20.dp
private val GroupInnerCorner = 4.dp

/** Keeps rows readable on unfolded and landscape screens. */
private val ListMaxWidth = 640.dp

/**
 * The wallet home. Everything that changes global behaviour lives on the Settings screen, so this
 * screen only deals with cards, the current emulation state, and notices the user must act on.
 */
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
    managementEnabled: Boolean = true,
    onDelete: (String) -> Unit = {},
    onAddToHomeScreen: (SavedCard) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    showPermissionBanner: Boolean = false,
    onPermissionBannerClick: () -> Unit = {},
    updateVersion: String? = null,
    onSkipUpdate: () -> Unit = {},
) {
    val uriHandler = LocalUriHandler.current
    var menuCardId by rememberSaveable { mutableStateOf<String?>(null) }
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
                    title = {
                        Text(
                            stringResource(R.string.cards),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    actions = {
                        if (managementEnabled) {
                            IconButton(onClick = onOpenSettings) {
                                Icon(
                                    painterResource(R.drawable.ic_settings),
                                    contentDescription = stringResource(R.string.settings),
                                )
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
        if (cards.isEmpty()) {
            EmptyWalletState(
                onAddCard = onAddCard,
                managementEnabled = managementEnabled,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        } else {
            val activeCard = cards.find { it.id == activeId }
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                // Bottom room so the add button never covers the last row's menu.
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = if (managementEnabled) 96.dp else 16.dp,
                ),
            ) {
                item(key = "status") {
                    EmulationStatusCard(
                        activeCard = activeCard,
                        busy = activeCard != null && activeCard.id == busyCardId,
                        managementEnabled = managementEnabled,
                        onToggleActive = activeCard?.let { card -> { onToggleActive(card.id) } },
                    )
                    Spacer(Modifier.height(20.dp))
                }
                item(key = "section") {
                    SectionHeader(
                        text = stringResource(R.string.your_cards),
                        trailing = {
                            Text(
                                cards.size.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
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
}

/** Section label used above groups of settings and lists. */
@Composable
internal fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .widthIn(max = ListMaxWidth)
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        if (trailing != null) {
            Spacer(Modifier.weight(1f))
            trailing()
        }
    }
}

/**
 * The current emulation state is the most important thing on this screen, so it gets a card of its
 * own instead of a single line of text. Tapping an active card here stops emulation, just like the
 * row in the list does.
 */
@Composable
private fun EmulationStatusCard(
    activeCard: SavedCard?,
    busy: Boolean,
    managementEnabled: Boolean,
    onToggleActive: (() -> Unit)?,
) {
    val active = activeCard != null
    val container = if (active) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val content = if (active) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val secondary = if (active) {
        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Card(
        onClick = onToggleActive ?: {},
        enabled = active && managementEnabled && !busy,
        modifier = Modifier
            .widthIn(max = ListMaxWidth)
            .fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
        shape = MaterialTheme.shapes.large,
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
                    .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_contactless),
                    contentDescription = null,
                    tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = activeCard
                        ?.let { stringResource(R.string.emulation_on, it.name) }
                        ?: stringResource(R.string.emulation_off),
                    style = MaterialTheme.typography.titleMedium,
                    color = content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                Text(
                    text = if (activeCard != null) {
                        maskedUid(activeCard.uid)
                    } else {
                        stringResource(R.string.emulation_hint)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(12.dp))
            when {
                busy -> CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 3.dp,
                    color = content,
                )
                active -> Text(
                    text = stringResource(R.string.active),
                    style = MaterialTheme.typography.labelLarge,
                    color = content,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(content.copy(alpha = 0.14f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}

/** No cards yet: a single illustration, a clear title, and the primary action. */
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
        Box(
            modifier = Modifier
                .size(112.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), CircleShape),
            )
            Icon(
                painterResource(R.drawable.ic_contactless),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(44.dp),
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.empty_cards_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.empty_cards_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (managementEnabled) {
            Spacer(Modifier.height(24.dp))
            FilledTonalButton(onClick = onAddCard) {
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
        modifier = Modifier
            .widthIn(max = ListMaxWidth)
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        leadingContent = {
            Icon(painterResource(R.drawable.ic_info), contentDescription = null)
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
        modifier = Modifier
            .widthIn(max = ListMaxWidth)
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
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
            .widthIn(max = ListMaxWidth)
            .fillMaxWidth()
            .background(if (active) colors.secondaryContainer else colors.surfaceContainerLow),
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
                .heightIn(min = 76.dp)
                .padding(start = 12.dp, top = 10.dp, end = 8.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) colors.primary else colors.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_contactless),
                    contentDescription = null,
                    tint = if (active) colors.onPrimary else colors.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = card.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = maskedUid(card.uid),
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondary,
                    fontFamily = FontFamily.Monospace,
                )
                if (isDefault) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (active) content else colors.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.default_card),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) content else colors.primary,
                        )
                    }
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
            Row(
                Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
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
                        card.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        maskedUid(card.uid),
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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
            busyCardId = null,
            defaultId = MockCards[1].id,
            onToggleActive = {},
            onToggleDefault = {},
            onAddCard = {},
            onEditCard = {},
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
        )
    }
}
