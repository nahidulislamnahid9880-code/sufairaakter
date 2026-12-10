package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.AssistantViewModel
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.CapabilitiesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SufairaTheme
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletPrimary
import kotlinx.serialization.Serializable

@Serializable
object AssistantRoute

@Serializable
object SettingsRoute

@Serializable
object CapabilitiesRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            SufairaTheme {
                SufairaAppRoot()
            }
        }
    }
}

@Composable
fun SufairaAppRoot() {
    val context = LocalContext.current
    val application = context.applicationContext as android.app.Application
    val viewModel: AssistantViewModel = viewModel(
        factory = AssistantViewModel.Factory(application),
    )

    val navController = rememberNavController()
    val assistantUiState by viewModel.assistantUiState.collectAsStateWithLifecycle()
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
    val permissionSnapshot by viewModel.permissionSnapshot.collectAsStateWithLifecycle()
    val providerStatuses by viewModel.providerStatuses.collectAsStateWithLifecycle()
    val connectionCheckMessage by viewModel.connectionCheckMessage.collectAsStateWithLifecycle()
    val isCheckingConnection by viewModel.isCheckingConnection.collectAsStateWithLifecycle()

    var showMicRationaleDialog by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshPermissionsAndVoices()
        if (granted) {
            viewModel.startVoiceListening()
        }
    }

    val requestMicWithRationale: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            if (assistantUiState.orbState == com.example.data.model.VoiceOrbState.LISTENING) {
                viewModel.cancelListening()
            } else {
                viewModel.startVoiceListening()
            }
        } else {
            showMicRationaleDialog = true
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionsAndVoices()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    NavHost(
        navController = navController,
        startDestination = AssistantRoute,
    ) {
        composable<AssistantRoute> {
            AssistantScreen(
                uiState = assistantUiState,
                onInputTextChanged = viewModel::onInputTextChanged,
                onSendMessage = { viewModel.submitUserMessage(it, fromVoice = false) },
                onMicClicked = requestMicWithRationale,
                onCancelListening = viewModel::cancelListening,
                onStopSpeaking = viewModel::stopSpeaking,
                onToggleContinuousMode = viewModel::toggleContinuousMode,
                onSpeakMessage = { viewModel.speakText(it, triggerContinuousAfter = false) },
                onDeleteMessage = viewModel::deleteMessage,
                onClearHistory = viewModel::clearAllHistory,
                onConfirmPendingStep = viewModel::confirmPendingStep,
                onCancelPendingStep = viewModel::cancelPendingStep,
                onOpenSettings = { navController.navigate(SettingsRoute) },
                onOpenCapabilities = { navController.navigate(CapabilitiesRoute) },
                onDismissBanner = viewModel::dismissBanner,
            )
        }

        composable<SettingsRoute> {
            SettingsScreen(
                settings = settings,
                ttsState = ttsState,
                permissionSnapshot = permissionSnapshot,
                providerStatuses = providerStatuses,
                connectionCheckMessageBn = connectionCheckMessage,
                isCheckingConnection = isCheckingConnection,
                onNavigateBack = { navController.popBackStack() },
                onSaveBackendConfig = viewModel::saveBackendConfig,
                onTestConnection = viewModel::refreshBackendStatus,
                onUpdateVoiceSettings = viewModel::updateVoiceSettings,
                onTestVoice = viewModel::testVoice,
                onOpenSystemTtsSettings = viewModel::openSystemTtsSettings,
                onToggleContinuousMode = viewModel::toggleContinuousMode,
                onUpdatePrivacySettings = viewModel::updatePrivacySettings,
                onRequestMicPermission = {
                    showMicRationaleDialog = true
                },
                onOpenWriteSettingsPermission = viewModel::openWriteSettingsPermission,
                onClearAllHistory = viewModel::clearAllHistory,
            )
        }

        composable<CapabilitiesRoute> {
            CapabilitiesScreen(
                onNavigateBack = { navController.popBackStack() },
                onSelectPrompt = { prompt ->
                    navController.popBackStack()
                    viewModel.submitUserMessage(prompt, fromVoice = false)
                },
            )
        }
    }

    if (showMicRationaleDialog) {
        AlertDialog(
            onDismissRequest = { showMicRationaleDialog = false },
            containerColor = SurfaceElevated,
            title = {
                Text(
                    text = stringResource(id = R.string.mic_permission_title_bn),
                    color = TextPrimary,
                )
            },
            text = {
                Text(
                    text = stringResource(id = R.string.mic_permission_rationale_bn),
                    color = TextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showMicRationaleDialog = false
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VioletPrimary,
                        contentColor = ObsidianBg,
                    ),
                ) {
                    Text(stringResource(id = R.string.mic_permission_grant_bn))
                }
            },
            dismissButton = {
                TextButton(onClick = { showMicRationaleDialog = false }) {
                    Text(stringResource(id = R.string.cancel_action_bn), color = TextSecondary)
                }
            },
        )
    }
}
