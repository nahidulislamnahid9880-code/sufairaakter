package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.agent.PermissionSnapshot
import com.example.data.local.SettingsRepository
import com.example.data.model.ProviderStatusDto
import com.example.data.model.SufairaSettings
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
import com.example.voice.TtsUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: SufairaSettings,
    ttsState: TtsUiState,
    permissionSnapshot: PermissionSnapshot,
    providerStatuses: List<ProviderStatusDto>,
    connectionCheckMessageBn: String?,
    isCheckingConnection: Boolean,
    onNavigateBack: () -> Unit,
    onSaveBackendConfig: (url: String, token: String) -> Unit,
    onTestConnection: (url: String, token: String) -> Unit,
    onUpdateVoiceSettings: (voiceName: String, rate: Float, pitch: Float) -> Unit,
    onTestVoice: () -> Unit,
    onOpenSystemTtsSettings: () -> Unit,
    onToggleContinuousMode: (Boolean) -> Unit,
    onUpdatePrivacySettings: (confirmSensitive: Boolean, shareHistory: Boolean, saveLocally: Boolean) -> Unit,
    onRequestMicPermission: () -> Unit,
    onOpenWriteSettingsPermission: () -> Unit,
    onClearAllHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var urlInput by remember(settings.backendUrl) { mutableStateOf(settings.backendUrl) }
    var tokenInput by remember(settings.clientToken) { mutableStateOf(settings.clientToken) }
    var showToken by remember { mutableStateOf(false) }
    var showDeployGuide by remember { mutableStateOf(false) }
    var speechRate by remember(settings.ttsSpeechRate) { mutableFloatStateOf(settings.ttsSpeechRate) }
    var pitch by remember(settings.ttsPitch) { mutableFloatStateOf(settings.ttsPitch) }
    var showClearDialog by remember { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current

    val urlValidation = remember(urlInput) {
        if (urlInput.isBlank()) null else SettingsRepository.validateBackendUrl(urlInput)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        topBar = {
            TopAppBar(
                title = { Text("সেটিংস ও গোপনীয়তা", color = TextPrimary) },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("settings_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ফিরে যান",
                            tint = TextPrimary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MidnightBg),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 1. Secure Backend & Hybrid AI Section
                SettingsSectionCard(
                    title = "সিকিউর ব্যাকএন্ড ও হাইব্রিড এআই",
                    icon = Icons.Filled.CloudDone,
                    accent = SapphireBlue,
                ) {
                    Text(
                        text = "OpenAI ও Gemini API কী শুধুমাত্র আপনার FastAPI ব্যাকএন্ড সার্ভারেই থাকে, অ্যাপের ভেতরে নয়।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it.trim() },
                        label = { Text("ব্যাকএন্ড সার্ভার URL (HTTPS)") },
                        placeholder = { Text("https://sufaira-akter-backend.onrender.com") },
                        singleLine = true,
                        isError = urlValidation?.isValid == false,
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    clipboardManager.getText()?.text?.trim()?.let { pasted ->
                                        if (pasted.isNotEmpty()) urlInput = pasted
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentPaste,
                                    contentDescription = "URL পেস্ট করুন",
                                    tint = SapphireBlue,
                                )
                            }
                        },
                        supportingText = {
                            if (urlValidation?.isValid == false) {
                                Text(urlValidation.errorBn.orEmpty(), color = CrimsonError)
                            } else {
                                Text("রিমোট সার্ভারে https:// অথবা এমুলেটরের জন্য http://10.0.2.2:8080 ব্যবহার করুন।", color = TextMuted)
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SapphireBlue,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backend_url_input"),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it.trim() },
                        label = { Text("ক্লায়েন্ট অ্যাক্সেস টোকেন (Bearer)") },
                        placeholder = { Text("SUFAIRA_CLIENT_TOKENS থেকে টোকেন দিন") },
                        singleLine = true,
                        visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        clipboardManager.getText()?.text?.trim()?.let { pasted ->
                                            if (pasted.isNotEmpty()) tokenInput = pasted
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentPaste,
                                        contentDescription = "টোকেন পেস্ট করুন",
                                        tint = SapphireBlue,
                                    )
                                }
                                IconButton(onClick = { showToken = !showToken }) {
                                    Icon(
                                        imageVector = if (showToken) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "টোকেন দেখুন/লুকান",
                                        tint = TextSecondary,
                                    )
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SapphireBlue,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("client_token_input"),
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { onSaveBackendConfig(urlInput, tokenInput) },
                            enabled = urlValidation?.isValid == true && tokenInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VioletPrimary,
                                contentColor = ObsidianBg,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_backend_button"),
                        ) {
                            Text("সংরক্ষণ করুন", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                onSaveBackendConfig(urlInput, tokenInput)
                                onTestConnection(urlInput, tokenInput)
                            },
                            enabled = !isCheckingConnection && urlValidation?.isValid == true && tokenInput.isNotBlank(),
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_backend_button"),
                        ) {
                            Text(
                                text = if (isCheckingConnection) "পরীক্ষা হচ্ছে…" else "সংযোগ পরীক্ষা",
                                color = ChampagneGold,
                            )
                        }
                    }

                    if (!connectionCheckMessageBn.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = connectionCheckMessageBn,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                        )
                    }

                    if (providerStatuses.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        providerStatuses.forEach { provider ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${provider.provider.uppercase()} (${provider.role}) • ${provider.model}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary,
                                )
                                Text(
                                    text = when {
                                        !provider.configured -> "সেট নেই"
                                        provider.healthy -> "সক্রিয়"
                                        else -> "ত্রুটি"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when {
                                        !provider.configured -> AmberWarning
                                        provider.healthy -> EmeraldSuccess
                                        else -> CrimsonError
                                    },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    TextButton(
                        onClick = { showDeployGuide = !showDeployGuide },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RocketLaunch,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (showDeployGuide) "ফোন থেকে ডিপ্লয় গাইড লুকান" else "ফোন থেকেই ফ্রি সার্ভার ডিপ্লয় গাইড দেখুন",
                            color = ChampagneGold,
                        )
                    }

                    AnimatedVisibility(visible = showDeployGuide) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SurfaceElevated.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "কম্পিউটার ছাড়াই Android ফোনের Chrome ব্রাউজার থেকে:",
                                style = MaterialTheme.typography.labelLarge,
                                color = ChampagneGold,
                            )
                            Text(
                                text = "১. GitHub অ্যাপ/ব্রাউজারে এই প্রজেক্ট আপলোড করুন (প্রজেক্টে render.yaml যুক্ত আছে)।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                            Text(
                                text = "২. Render.com-এ লগইন করে New -> Blueprint থেকে আপনার রিপোজিটরি সিলেক্ট করুন।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                            Text(
                                text = "৩. Render-এর ফর্মে OPENAI_API_KEY ও GEMINI_API_KEY পেস্ট করে Apply দিন। SUFAIRA_CLIENT_TOKENS Render নিজেই তৈরি করবে।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                            Text(
                                text = "৪. ডিপ্লয় শেষে পাওয়া https://...onrender.com লিংক এবং Render Environment থেকে SUFAIRA_CLIENT_TOKENS কপি করে ওপরে পেস্ট করুন।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        }
                    }
                }

                // 2. Bengali Female Voice & Speech Section
                SettingsSectionCard(
                    title = "বাংলা কণ্ঠ ও স্পিচ সেটিংস",
                    icon = Icons.Filled.RecordVoiceOver,
                    accent = ChampagneGold,
                ) {
                    Text(
                        text = ttsState.statusMessageBn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (ttsState.bengaliSupported) EmeraldSuccess else AmberWarning,
                    )

                    if (ttsState.availableVoices.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "ডিভাইসে উপলব্ধ বাংলা কণ্ঠ:",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                        )
                        ttsState.availableVoices.forEach { voice ->
                            val selected = (settings.preferredTtsVoiceName.ifBlank { ttsState.activeVoiceName }) == voice.name
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onUpdateVoiceSettings(voice.name, speechRate, pitch)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { onUpdateVoiceSettings(voice.name, speechRate, pitch) },
                                    colors = RadioButtonDefaults.colors(selectedColor = ChampagneGold),
                                )
                                Column {
                                    Text(voice.displayLabel, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                                    Text(voice.localeTag, color = TextMuted, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("কথার গতি: ${String.format("%.2f", speechRate)}x", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = speechRate,
                        onValueChange = { speechRate = it },
                        onValueChangeFinished = {
                            onUpdateVoiceSettings(settings.preferredTtsVoiceName, speechRate, pitch)
                        },
                        valueRange = 0.7f..1.35f,
                        colors = SliderDefaults.colors(thumbColor = ChampagneGold, activeTrackColor = VioletPrimary),
                    )

                    Text("কণ্ঠের সুর (Pitch): ${String.format("%.2f", pitch)}", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = pitch,
                        onValueChange = { pitch = it },
                        onValueChangeFinished = {
                            onUpdateVoiceSettings(settings.preferredTtsVoiceName, speechRate, pitch)
                        },
                        valueRange = 0.8f..1.3f,
                        colors = SliderDefaults.colors(thumbColor = ChampagneGold, activeTrackColor = VioletPrimary),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onTestVoice,
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = ObsidianBg),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_voice_button"),
                        ) {
                            Text("কণ্ঠ পরীক্ষা", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onOpenSystemTtsSettings,
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("সিস্টেম TTS", color = TextPrimary)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    SettingSwitchRow(
                        title = "ধারাবাহিক কথোপকথন মোড",
                        subtitle = "উত্তর বলা শেষ হলে স্বয়ংক্রিয়ভাবে আবার শুনবে",
                        checked = settings.continuousConversation,
                        onCheckedChange = onToggleContinuousMode,
                    )
                }

                // 3. Privacy & Safety Controls
                SettingsSectionCard(
                    title = "গোপনীয়তা ও নিরাপত্তা নিয়ন্ত্রণ",
                    icon = Icons.Filled.PrivacyTip,
                    accent = VioletPrimary,
                ) {
                    SettingSwitchRow(
                        title = "সংবেদনশীল কাজের আগে অনুমতি নিন",
                        subtitle = "কল ডায়াল, এসএমএস ড্রাফট বা সেটিংস পরিবর্তনের আগে নিশ্চিতকরণ চাইবে",
                        checked = settings.confirmSensitiveActions,
                        onCheckedChange = {
                            onUpdatePrivacySettings(it, settings.shareHistoryWithAi, settings.saveHistoryLocally)
                        },
                    )
                    SettingSwitchRow(
                        title = "AI-কে সাম্প্রতিক প্রসঙ্গ পাঠান",
                        subtitle = "ধারাবাহিক কথোপকথনের জন্য শেষ কয়েকটি বার্তা সার্ভারে পাঠানো হবে",
                        checked = settings.shareHistoryWithAi,
                        onCheckedChange = {
                            onUpdatePrivacySettings(settings.confirmSensitiveActions, it, settings.saveHistoryLocally)
                        },
                    )
                    SettingSwitchRow(
                        title = "ফোনে কথোপকথন সংরক্ষণ করুন",
                        subtitle = "বন্ধ করলে নতুন কথোপকথন লোকাল ডেটাবেসে সংরক্ষিত হবে না",
                        checked = settings.saveHistoryLocally,
                        onCheckedChange = {
                            onUpdatePrivacySettings(settings.confirmSensitiveActions, settings.shareHistoryWithAi, it)
                        },
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showClearDialog = true },
                        border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_clear_history_button"),
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = CrimsonError)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("সব কথোপকথনের ইতিহাস মুছে ফেলুন", color = CrimsonError)
                    }
                }

                // 4. Android Permissions Transparency
                SettingsSectionCard(
                    title = "অ্যান্ড্রয়েড অনুমতিসমূহ",
                    icon = Icons.Filled.Security,
                    accent = EmeraldSuccess,
                ) {
                    PermissionRow(
                        name = "মাইক্রোফোন (RECORD_AUDIO)",
                        reason = "আপনার বাংলা ভয়েস কমান্ড শুনতে ব্যবহৃত হয়। কোনো গোপন রেকর্ডিং করা হয় না।",
                        granted = permissionSnapshot.microphoneGranted,
                        actionLabel = "অনুমতি দিন",
                        onActionClick = onRequestMicPermission,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    PermissionRow(
                        name = "সিস্টেম সেটিংস পরিবর্তন (WRITE_SETTINGS)",
                        reason = "শুধুমাত্র আপনি চাইলে ডিসপ্লে ব্রাইটনেস সেটিংস নিয়ন্ত্রণে লাগে (ঐচ্ছিক)।",
                        granted = permissionSnapshot.writeSettingsGranted,
                        actionLabel = "সেটিংস খুলুন",
                        onActionClick = onOpenWriteSettingsPermission,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    PermissionRow(
                        name = "অ্যালার্ম ও টাইমার (SET_ALARM)",
                        reason = "ক্লক অ্যাপে অ্যালার্ম বা টাইমার সেট করতে ব্যবহৃত হয়।",
                        granted = permissionSnapshot.setAlarmDeclared,
                        actionLabel = null,
                        onActionClick = {},
                    )
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = SurfaceElevated,
            title = { Text("সব ইতিহাস মুছবেন?", color = TextPrimary) },
            text = { Text("সব সংরক্ষিত চ্যাট ও অ্যাকশন লগ স্থায়ীভাবে মুছে যাবে।", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        onClearAllHistory()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                ) {
                    Text("মুছে ফেলুন", color = ObsidianBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("বাতিল", color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: androidx.compose.ui.graphics.Color,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        border = BorderStroke(1.dp, GlassBorder),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = accent)
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBg,
                checkedTrackColor = VioletPrimary,
            ),
        )
    }
}

@Composable
private fun PermissionRow(
    name: String,
    reason: String,
    granted: Boolean,
    actionLabel: String?,
    onActionClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceElevated.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
            contentDescription = null,
            tint = if (granted) EmeraldSuccess else AmberWarning,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            Text(reason, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text(
                text = if (granted) "অনুমতি সক্রিয়" else "অনুমতি প্রয়োজন",
                style = MaterialTheme.typography.labelMedium,
                color = if (granted) EmeraldSuccess else AmberWarning,
            )
        }
        if (!granted && actionLabel != null) {
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onActionClick,
                border = BorderStroke(1.dp, SapphireBlue),
            ) {
                Text(actionLabel, color = SapphireBlue)
            }
        }
    }
}
