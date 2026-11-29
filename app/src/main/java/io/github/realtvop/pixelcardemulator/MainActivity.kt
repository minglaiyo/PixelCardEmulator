package io.github.realtvop.pixelcardemulator

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/** Editor target for a card that does not exist yet. Never collides with an id, which is a UUID. */
private const val NewCard = "new"

class MainActivity : ComponentActivity() {
    private val viewModel: CardsViewModel by viewModels()
    private val updates: UpdateViewModel by viewModels()
    private var automaticPickerEnabled by mutableStateOf(false)
    private val wirelessPermissions = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        if (requiredWirelessPermissions().all { result[it] == true || checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }) {
            beginWirelessDebuggingSetup()
        } else {
            viewModel.reportPermissionSetupError(R.string.wireless_permissions_denied)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        automaticPickerEnabled = Settings.canDrawOverlays(this)
        enableEdgeToEdge()
        setContent {
            PixelCardTheme {
                // Three destinations, so a single value stands in for a navigation library: the list,
                // the settings page, or the editor on a card (or on a new card when the id is "new").
                // Back is the system default: it closes the current destination and returns to the list.
                var editorTarget by rememberSaveable { mutableStateOf<String?>(null) }
                var settingsOpen by rememberSaveable { mutableStateOf(false) }

                when {
                    settingsOpen -> SettingsScreen(
                        forceRaw = viewModel.forceRaw,
                        onToggleForceRaw = viewModel::toggleForceRaw,
                        restartDiscoveryAfterSwitch = viewModel.restartDiscoveryAfterSwitch,
                        onToggleRestartDiscoveryAfterSwitch = viewModel::toggleRestartDiscoveryAfterSwitch,
                        language = viewModel.language,
                        onLanguageSelected = viewModel::setLanguage,
                        automaticPickerEnabled = automaticPickerEnabled,
                        onAutomaticPickerClick = ::openAutomaticPickerSettings,
                        onBack = { settingsOpen = false },
                    )

                    editorTarget == null -> CardListScreen(
                        cards = viewModel.cards,
                        activeId = viewModel.activeId,
                        busyCardId = viewModel.emulatorUiState.busyCardId,
                        defaultId = viewModel.defaultId,
                        onToggleActive = viewModel::toggleActive,
                        onToggleDefault = viewModel::toggleDefault,
                        onAddCard = { editorTarget = NewCard },
                        onEditCard = { editorTarget = it },
                        onDelete = viewModel::delete,
                        onAddToHomeScreen = { card ->
                            if (!CardShortcuts.requestPin(this, card)) {
                                Toast.makeText(this, R.string.shortcut_not_supported, Toast.LENGTH_SHORT).show()
                            }
                        },
                        onOpenSettings = { settingsOpen = true },
                        showPermissionBanner = !viewModel.secureSettingsGranted && !viewModel.forceRaw,
                        onPermissionBannerClick = viewModel::showPermissionPrompt,
                        updateVersion = updates.availableVersion,
                        onSkipUpdate = updates::skip,
                    )

                    else -> {
                        val target = editorTarget
                        val card = viewModel.cards.find { it.id == target }
                        CardEditorScreen(
                            card = card,
                            onBack = { editorTarget = null },
                            onSave = { name, uid ->
                                if (card == null) viewModel.add(name, uid) else viewModel.update(card.id, name, uid)
                                editorTarget = null
                            },
                            onDelete = {
                                card?.let { viewModel.delete(it.id) }
                                editorTarget = null
                            },
                        )
                    }
                }

                val emulatorState = viewModel.emulatorUiState
                if (emulatorState.permissionRequired) {
                    SecureSettingsPermissionDialog(
                        command = viewModel.grantCommand,
                        busy = emulatorState.permissionGrantBusy,
                        status = emulatorState.permissionGrantStatus,
                        error = emulatorState.permissionGrantError,
                        onShizuku = viewModel::grantPermissionWithShizuku,
                        onWirelessDebugging = ::requestWirelessDebuggingSetup,
                        onDismiss = viewModel::dismissPermissionPrompt,
                    )
                    LaunchedEffect(Unit) {
                        while (true) {
                            delay(1000)
                            viewModel.refreshPermission()
                        }
                    }
                }
                emulatorState.error?.let { message ->
                    AlertDialog(
                        onDismissRequest = viewModel::dismissError,
                        title = { Text(getString(R.string.nfc_operation_failed)) },
                        text = { Text(message) },
                        confirmButton = {
                            TextButton(onClick = viewModel::dismissError) { Text(getString(R.string.ok)) }
                        },
                    )
                }
                if (emulatorState.experimentalRawConfirmationRequired) {
                    AlertDialog(
                        onDismissRequest = viewModel::dismissExperimentalRawConfirmation,
                        title = { Text(getString(R.string.experimental_raw_title)) },
                        text = { Text(getString(R.string.experimental_raw_message)) },
                        confirmButton = {
                            TextButton(onClick = viewModel::confirmExperimentalRaw) {
                                Text(getString(R.string.continue_action))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = viewModel::dismissExperimentalRawConfirmation) {
                                Text(getString(R.string.cancel))
                            }
                        },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        automaticPickerEnabled = Settings.canDrawOverlays(this)
        viewModel.attachActivity(this)
        viewModel.refreshPermission()
        viewModel.refreshActiveCard()
        CardShortcuts.refresh(this)
    }

    override fun onPause() {
        viewModel.detachActivity(this)
        super.onPause()
    }

    override fun onStart() {
        super.onStart()
        AppVisibility.activityStarted()
    }

    override fun onStop() {
        AppVisibility.activityStopped()
        super.onStop()
    }

    private fun openAutomaticPickerSettings() {
        startActivity(
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName"),
            ),
        )
    }

    private fun requestWirelessDebuggingSetup() {
        val missing = requiredWirelessPermissions().filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            beginWirelessDebuggingSetup()
        } else {
            wirelessPermissions.launch(missing.toTypedArray())
        }
    }

    private fun requiredWirelessPermissions(): List<String> = buildList {
        add(Manifest.permission.POST_NOTIFICATIONS)
        if (Build.VERSION.SDK_INT >= 37) add(Manifest.permission.ACCESS_LOCAL_NETWORK)
    }

    private fun beginWirelessDebuggingSetup() {
        WirelessDebuggingService.begin(this)
        startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
    }
}
