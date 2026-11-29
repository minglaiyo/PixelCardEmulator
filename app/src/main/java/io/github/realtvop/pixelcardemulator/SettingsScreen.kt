package io.github.realtvop.pixelcardemulator

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp

/** Maximum width keeps grouped settings comfortable on foldables and landscape screens. */
private val SettingsMaxWidth = 640.dp

private const val GitHubRepoUrl = "https://github.com/realtvop/PixelCardEmulator"

/**
 * All global switches in one place, grouped like Android's own Settings app: a section label, a
 * rounded container, and rows that are either switches or links to another choice.
 */
@Composable
fun SettingsScreen(
    forceRaw: Boolean,
    onToggleForceRaw: () -> Unit,
    restartDiscoveryAfterSwitch: Boolean,
    onToggleRestartDiscoveryAfterSwitch: () -> Unit,
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    automaticPickerEnabled: Boolean,
    onAutomaticPickerClick: () -> Unit,
    onBack: () -> Unit,
) {
    var languageDialogOpen by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.settings),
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
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = SettingsMaxWidth)) {
                Spacer(Modifier.height(8.dp))
                SectionHeader(stringResource(R.string.general))
                SettingsGroup {
                    SettingsNavigationRow(
                        icon = painterResource(R.drawable.ic_language),
                        title = stringResource(R.string.language),
                        subtitle = stringResource(language.label),
                        onClick = { languageDialogOpen = true },
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        icon = painterResource(R.drawable.ic_contactless),
                        title = stringResource(R.string.automatic_card_picker),
                        subtitle = stringResource(R.string.automatic_card_picker_summary),
                        checked = automaticPickerEnabled,
                        onToggle = onAutomaticPickerClick,
                    )
                }

                SectionHeader(stringResource(R.string.advanced))
                SettingsGroup {
                    SettingsSwitchRow(
                        icon = painterResource(R.drawable.ic_dice),
                        title = stringResource(R.string.raw_nci_mode),
                        subtitle = stringResource(R.string.raw_nci_summary),
                        checked = forceRaw,
                        onToggle = onToggleForceRaw,
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        icon = painterResource(R.drawable.ic_settings),
                        title = stringResource(R.string.brief_disconnect_on_card_switch),
                        subtitle = stringResource(R.string.disconnect_summary),
                        checked = restartDiscoveryAfterSwitch,
                        onToggle = onToggleRestartDiscoveryAfterSwitch,
                    )
                }

                SectionHeader(stringResource(R.string.about))
                SettingsGroup {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.version)) },
                        supportingContent = { Text(BuildConfig.VERSION_NAME) },
                        leadingContent = {
                            Icon(
                                painterResource(R.drawable.ic_info),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    )
                    SettingsDivider()
                    SettingsNavigationRow(
                        icon = Icons.Rounded.Star,
                        title = stringResource(R.string.star_on_github),
                        subtitle = null,
                        onClick = { uriHandler.openUri(GitHubRepoUrl) },
                    )
                }
                Spacer(Modifier.height(24.dp))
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

@Composable
private fun SettingsGroup(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        content = {
            Column {
                content()
            }
        },
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(Modifier.padding(start = 56.dp))
}

@Composable
private fun SettingsSwitchRow(
    icon: androidx.compose.ui.graphics.painter.Painter,
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = { onToggle() }),
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        leadingContent = {
            Icon(
                painter = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        },
        headlineContent = { Text(title, style = MaterialTheme.typography.bodyLarge) },
        supportingContent = {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingContent = {
            Switch(checked = checked, onCheckedChange = null)
        },
    )
}

@Composable
private fun SettingsNavigationRow(
    icon: androidx.compose.ui.graphics.painter.Painter,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
) {
    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clickable(role = Role.Button, onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        leadingContent = {
            Icon(
                painter = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        },
        headlineContent = { Text(title, style = MaterialTheme.typography.bodyLarge) },
        supportingContent = {
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        trailingContent = {
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        },
    )
}

@Composable
private fun SettingsNavigationRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
) {
    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clickable(role = Role.Button, onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        leadingContent = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        },
        headlineContent = { Text(title, style = MaterialTheme.typography.bodyLarge) },
        supportingContent = {
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        trailingContent = {
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        },
    )
}

/** Choosing a language applies it straight away, which is why there is no confirm button. */
@Composable
internal fun LanguageDialog(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painterResource(R.drawable.ic_language),
                contentDescription = null,
            )
        },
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

@PreviewLightDark
@Composable
private fun SettingsScreenPreview() {
    PixelCardTheme {
        SettingsScreen(
            forceRaw = false,
            onToggleForceRaw = {},
            restartDiscoveryAfterSwitch = true,
            onToggleRestartDiscoveryAfterSwitch = {},
            language = AppLanguage.SystemDefault,
            onLanguageSelected = {},
            automaticPickerEnabled = false,
            onAutomaticPickerClick = {},
            onBack = {},
        )
    }
}
