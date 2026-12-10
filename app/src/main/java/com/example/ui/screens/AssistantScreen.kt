package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AgentStepUi
import com.example.data.model.BackendConnectionState
import com.example.data.model.ChatMessage
import com.example.data.model.VoiceOrbState
import com.example.ui.components.AnimatedVoiceOrb
import com.example.ui.components.ChatMessageCard
import com.example.ui.components.PendingConfirmationCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.VioletSoft

data class AssistantScreenUiState(
    val messages: List<ChatMessage> = emptyList(),
    val orbState: VoiceOrbState = VoiceOrbState.IDLE,
    val rmsNormalized: Float = 0f,
    val partialTranscript: String = "",
    val inputText: String = "",
    val backendState: BackendConnectionState = BackendConnectionState.UNCONFIGURED,
    val isContinuousMode: Boolean = false,
    val isTtsSpeaking: Boolean = false,
    val pendingConfirmationStep: AgentStepUi? = null,
    val bannerMessageBn: String? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantScreen(
    uiState: AssistantScreenUiState,
    onInputTextChanged: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onMicClicked: () -> Unit,
    onCancelListening: () -> Unit,
    onStopSpeaking: () -> Unit,
    onToggleContinuousMode: (Boolean) -> Unit,
    onSpeakMessage: (String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onClearHistory: () -> Unit,
    onConfirmPendingStep: () -> Unit,
    onCancelPendingStep: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCapabilities: () -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showClearConfirmDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(MidnightBg, ObsidianBg, Color(0xFF06050E)),
                    ),
                ),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 720.dp

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    AssistantTopBar(
                        backendState = uiState.backendState,
                        hasMessages = uiState.messages.isNotEmpty(),
                        onOpenCapabilities = onOpenCapabilities,
                        onRequestClearHistory = { showClearConfirmDialog = true },
                        onOpenSettings = onOpenSettings,
                    )

                    AnimatedVisibility(visible = uiState.backendState == BackendConnectionState.UNCONFIGURED) {
                        UnconfiguredBackendBanner(
                            onOpenSettings = onOpenSettings,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }

                    AnimatedVisibility(visible = !uiState.bannerMessageBn.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = CrimsonError.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WarningAmber,
                                    contentDescription = null,
                                    tint = CrimsonError,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = uiState.bannerMessageBn.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = onDismissBanner,
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "সতর্কতা বন্ধ করুন",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (isWideScreen) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            // Supporting Voice Orb Pane
                            Column(
                                modifier = Modifier
                                    .weight(0.4f)
                                    .fillMaxHeight()
                                    .padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                VoiceHeroPanel(
                                    uiState = uiState,
                                    orbSizeDp = 200,
                                    onMicClicked = onMicClicked,
                                    onCancelListening = onCancelListening,
                                    onStopSpeaking = onStopSpeaking,
                                    onToggleContinuousMode = onToggleContinuousMode,
                                )
                            }

                            // Conversation + Composer Pane
                            Column(
                                modifier = Modifier
                                    .weight(0.6f)
                                    .fillMaxHeight(),
                            ) {
                                ConversationAndComposer(
                                    uiState = uiState,
                                    onInputTextChanged = onInputTextChanged,
                                    onSendMessage = onSendMessage,
                                    onMicClicked = onMicClicked,
                                    onSpeakMessage = onSpeakMessage,
                                    onDeleteMessage = onDeleteMessage,
                                    onConfirmPendingStep = onConfirmPendingStep,
                                    onCancelPendingStep = onCancelPendingStep,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            VoiceHeroPanel(
                                uiState = uiState,
                                orbSizeDp = if (uiState.messages.isEmpty()) 168 else 118,
                                onMicClicked = onMicClicked,
                                onCancelListening = onCancelListening,
                                onStopSpeaking = onStopSpeaking,
                                onToggleContinuousMode = onToggleContinuousMode,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            )

                            ConversationAndComposer(
                                uiState = uiState,
                                onInputTextChanged = onInputTextChanged,
                                onSendMessage = onSendMessage,
                                onMicClicked = onMicClicked,
                                onSpeakMessage = onSpeakMessage,
                                onDeleteMessage = onDeleteMessage,
                                onConfirmPendingStep = onConfirmPendingStep,
                                onCancelPendingStep = onCancelPendingStep,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            containerColor = SurfaceElevated,
            title = {
                Text("কথোপকথনের ইতিহাস মুছবেন?", color = TextPrimary)
            },
            text = {
                Text(
                    "আপনার ডিভাইসে সংরক্ষিত সুফাইরা আক্তারের সাথে সব কথোপকথন স্থায়ীভাবে মুছে যাবে।",
                    color = TextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirmDialog = false
                        onClearHistory()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                ) {
                    Text("হ্যাঁ, মুছে ফেলুন", color = ObsidianBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("বাতিল", color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun AssistantTopBar(
    backendState: BackendConnectionState,
    hasMessages: Boolean,
    onOpenCapabilities: () -> Unit,
    onRequestClearHistory: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Image(
                painter = painterResource(id = R.drawable.sufaira_emblem_1796895953274),
                contentDescription = stringResource(id = R.string.assistant_name_bn),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .border(1.dp, ChampagneGold.copy(alpha = 0.65f), CircleShape),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = stringResource(id = R.string.assistant_name_bn),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                ProviderStatusChip(backendState = backendState)
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onOpenCapabilities,
                modifier = Modifier.testTag("capabilities_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Explore,
                    contentDescription = stringResource(id = R.string.capabilities_title_bn),
                    tint = SapphireBlue,
                )
            }
            if (hasMessages) {
                IconButton(
                    onClick = onRequestClearHistory,
                    modifier = Modifier.testTag("clear_history_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteSweep,
                        contentDescription = stringResource(id = R.string.clear_history_bn),
                        tint = TextSecondary,
                    )
                }
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("settings_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(id = R.string.settings_title_bn),
                    tint = ChampagneGold,
                )
            }
        }
    }
}

@Composable
private fun ProviderStatusChip(backendState: BackendConnectionState) {
    val (label, dotColor) = when (backendState) {
        BackendConnectionState.UNCONFIGURED -> "সেটআপ প্রয়োজন" to AmberWarning
        BackendConnectionState.CHECKING -> "সংযোগ পরীক্ষা হচ্ছে…" to SapphireBlue
        BackendConnectionState.OPENAI_ACTIVE -> "OpenAI প্রাইমারি সক্রিয়" to EmeraldSuccess
        BackendConnectionState.GEMINI_FALLBACK -> "Gemini ফলব্যাক সক্রিয়" to ChampagneGold
        BackendConnectionState.DISCONNECTED -> "সার্ভার সংযোগ বিচ্ছিন্ন" to CrimsonError
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = dotColor,
        )
    }
}

@Composable
private fun UnconfiguredBackendBanner(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenSettings)
            .testTag("setup_backend_banner"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = VioletSoft.copy(alpha = 0.6f)),
        border = BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = ChampagneGold,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = R.string.backend_not_configured_bn),
                    style = MaterialTheme.typography.labelLarge,
                    color = ChampagneGold,
                )
                Text(
                    text = "OpenAI ও Gemini এআই ব্রেন চালাতে সেটিংসে HTTPS ব্যাকএন্ড URL ও টোকেন দিন।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun VoiceHeroPanel(
    uiState: AssistantScreenUiState,
    orbSizeDp: Int,
    onMicClicked: () -> Unit,
    onCancelListening: () -> Unit,
    onStopSpeaking: () -> Unit,
    onToggleContinuousMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedVoiceOrb(
            orbState = uiState.orbState,
            rmsNormalized = uiState.rmsNormalized,
            onClick = {
                when (uiState.orbState) {
                    VoiceOrbState.LISTENING -> onCancelListening()
                    VoiceOrbState.SPEAKING -> onStopSpeaking()
                    else -> onMicClicked()
                }
            },
            orbSize = orbSizeDp.dp,
        )

        Spacer(modifier = Modifier.height(6.dp))

        val statusLabel = when (uiState.orbState) {
            VoiceOrbState.IDLE -> stringResource(id = R.string.status_ready_bn)
            VoiceOrbState.LISTENING -> stringResource(id = R.string.status_listening_bn)
            VoiceOrbState.THINKING -> stringResource(id = R.string.status_thinking_bn)
            VoiceOrbState.SPEAKING -> stringResource(id = R.string.status_speaking_bn)
            VoiceOrbState.AWAITING_CONFIRMATION -> stringResource(id = R.string.status_confirming_bn)
        }
        Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelLarge,
            color = when (uiState.orbState) {
                VoiceOrbState.LISTENING -> SapphireBlue
                VoiceOrbState.THINKING -> ChampagneGold
                VoiceOrbState.SPEAKING -> VioletPrimary
                VoiceOrbState.AWAITING_CONFIRMATION -> AmberWarning
                VoiceOrbState.IDLE -> TextSecondary
            },
        )

        AnimatedVisibility(visible = uiState.partialTranscript.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .widthIn(max = 460.dp),
                shape = RoundedCornerShape(14.dp),
                color = SurfaceElevated.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, SapphireBlue.copy(alpha = 0.45f)),
            ) {
                Text(
                    text = "“${uiState.partialTranscript}”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }

        Row(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = uiState.isContinuousMode,
                onClick = { onToggleContinuousMode(!uiState.isContinuousMode) },
                label = {
                    Text("ধারাবাহিক কথোপকথন", style = MaterialTheme.typography.labelMedium)
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = VioletSoft,
                    selectedLabelColor = ChampagneGold,
                    selectedLeadingIconColor = ChampagneGold,
                ),
                modifier = Modifier.testTag("continuous_mode_chip"),
            )

            if (uiState.orbState == VoiceOrbState.LISTENING) {
                OutlinedButton(
                    onClick = onCancelListening,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("cancel_listening_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        tint = CrimsonError,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(id = R.string.stop_listening_bn), color = CrimsonError)
                }
            }

            if (uiState.isTtsSpeaking) {
                OutlinedButton(
                    onClick = onStopSpeaking,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.65f)),
                    modifier = Modifier.testTag("stop_speaking_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.StopCircle,
                        contentDescription = null,
                        tint = ChampagneGold,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(id = R.string.stop_speaking_bn), color = ChampagneGold)
                }
            }
        }
    }
}

@Composable
private fun ConversationAndComposer(
    uiState: AssistantScreenUiState,
    onInputTextChanged: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onMicClicked: () -> Unit,
    onSpeakMessage: (String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onConfirmPendingStep: () -> Unit,
    onCancelPendingStep: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    Column(modifier = modifier) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (uiState.messages.isEmpty()) {
                EmptyGreetingState(
                    onQuickPromptClick = onSendMessage,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                )
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(uiState.messages, key = { it.id }) { msg ->
                        ChatMessageCard(
                            message = msg,
                            onSpeakReply = onSpeakMessage,
                            onDeleteMessage = onDeleteMessage,
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = uiState.pendingConfirmationStep != null) {
            uiState.pendingConfirmationStep?.let { step ->
                PendingConfirmationCard(
                    step = step,
                    onConfirm = onConfirmPendingStep,
                    onCancel = onCancelPendingStep,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }

        // Bottom composer with keyboard & navigation bar insets
        Surface(
            color = SurfaceDark.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, GlassBorder),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = uiState.inputText,
                    onValueChange = onInputTextChanged,
                    placeholder = {
                        Text(
                            text = stringResource(id = R.string.input_placeholder_bn),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                        )
                    },
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (uiState.inputText.isNotBlank()) {
                                onSendMessage(uiState.inputText)
                            }
                        },
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VioletPrimary,
                        unfocusedBorderColor = GlassBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = ChampagneGold,
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("message_input_field"),
                )

                if (uiState.inputText.isNotBlank()) {
                    FilledIconButton(
                        onClick = { onSendMessage(uiState.inputText) },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = ChampagneGold,
                            contentColor = ObsidianBg,
                        ),
                        modifier = Modifier
                            .size(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("send_message_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "বার্তা পাঠান",
                        )
                    }
                }

                FilledIconButton(
                    onClick = onMicClicked,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (uiState.orbState == VoiceOrbState.LISTENING) {
                            SapphireBlue
                        } else {
                            VioletPrimary
                        },
                        contentColor = ObsidianBg,
                    ),
                    modifier = Modifier
                        .size(52.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("mic_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = stringResource(id = R.string.mic_content_desc),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyGreetingState(
    onQuickPromptClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val quickPrompts = listOf(
        "আজকের তারিখ ও সময় বলো",
        "ইউটিউব খোলো",
        "সকাল ৭টার অ্যালার্ম দাও",
        "ওয়াই-ফাই সেটিংস খোলো",
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(id = R.string.assistant_greeting_bn),
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "মাইক বোতামে ট্যাপ করে বাংলায় কথা বলুন অথবা নিচের দ্রুত কমান্ডগুলো চেষ্টা করুন।",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            quickPrompts.forEachIndexed { idx, prompt ->
                AssistChip(
                    onClick = { onQuickPromptClick(prompt) },
                    label = { Text(prompt, color = TextPrimary) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = SurfaceElevated,
                    ),
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.testTag("quick_prompt_$idx"),
                )
            }
        }
    }
}
