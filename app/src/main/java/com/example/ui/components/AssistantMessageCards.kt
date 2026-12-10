package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AgentStepUi
import com.example.data.model.ChatMessage
import com.example.data.model.MessageRole
import com.example.data.model.StepStatus
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.SapphireSoft
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.VioletSoft

@Composable
fun ChatMessageCard(
    message: ChatMessage,
    onSpeakReply: (String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isUser = message.role == MessageRole.USER
    val isError = message.role == MessageRole.SYSTEM_ERROR

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth(if (isUser) 0.84f else 0.94f),
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isUser) 20.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 20.dp,
            ),
            colors = CardDefaults.cardColors(
                containerColor = when {
                    isUser -> SapphireSoft.copy(alpha = 0.72f)
                    isError -> CrimsonError.copy(alpha = 0.14f)
                    else -> SurfaceDark.copy(alpha = 0.92f)
                },
            ),
            border = BorderStroke(
                1.dp,
                when {
                    isUser -> SapphireBlue.copy(alpha = 0.4f)
                    isError -> CrimsonError.copy(alpha = 0.45f)
                    else -> GlassBorder
                },
            ),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = when {
                                isUser -> "আপনি"
                                isError -> "সিস্টেম বার্তা"
                                else -> "সুফাইরা আক্তার"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = when {
                                isUser -> SapphireBlue
                                isError -> CrimsonError
                                else -> ChampagneGold
                            },
                            fontWeight = FontWeight.Bold,
                        )
                        if (!isUser && !isError && !message.providerUsed.isNullOrBlank()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            ProviderBadge(
                                provider = message.providerUsed,
                                fallbackTriggered = message.fallbackTriggered,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!isUser && !isError) {
                            IconButton(
                                onClick = { onSpeakReply(message.text) },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VolumeUp,
                                    contentDescription = "বার্তা শুনুন",
                                    tint = VioletPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = { onDeleteMessage(message.id) },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "বার্তা মুছুন",
                                tint = TextMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary,
                )

                if (!message.intentSummaryBn.isNullOrBlank() && !isUser) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "উদ্দেশ্য: ${message.intentSummaryBn}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                    )
                }

                if (message.steps.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceElevated.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                            .padding(10.dp),
                    ) {
                        Text(
                            text = "এজেন্ট কাজের ধাপ",
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampagneGold,
                        )
                        message.steps.forEach { step ->
                            AgentStepRow(step = step)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderBadge(provider: String, fallbackTriggered: Boolean) {
    val label = when {
        provider.equals("openai", ignoreCase = true) -> "OpenAI"
        fallbackTriggered -> "Gemini ফলব্যাক"
        else -> "Gemini"
    }
    val tint = if (fallbackTriggered) ChampagneGold else VioletPrimary
    Surface(
        shape = RoundedCornerShape(50),
        color = tint.copy(alpha = 0.16f),
        border = BorderStroke(0.8.dp, tint.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(11.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
            )
        }
    }
}

@Composable
private fun AgentStepRow(step: AgentStepUi) {
    val (icon, tint, statusLabel) = when (step.status) {
        StepStatus.PENDING -> Triple(Icons.Filled.HourglassTop, TextMuted, "অপেক্ষমাণ")
        StepStatus.AWAITING_CONFIRMATION -> Triple(Icons.Filled.Shield, AmberWarning, "অনুমতির অপেক্ষায়")
        StepStatus.RUNNING -> Triple(Icons.Filled.PlayArrow, SapphireBlue, "চলছে")
        StepStatus.SUCCEEDED -> Triple(Icons.Filled.CheckCircle, EmeraldSuccess, "সফল")
        StepStatus.FAILED -> Triple(Icons.Filled.ErrorOutline, CrimsonError, "ব্যর্থ")
        StepStatus.CANCELLED -> Triple(Icons.Filled.Cancel, TextMuted, "বাতিল")
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = statusLabel,
                    tint = tint,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = step.titleBn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
            )
        }
        if (!step.resultMessageBn.isNullOrBlank()) {
            Text(
                text = step.resultMessageBn,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                modifier = Modifier.padding(start = 22.dp, top = 2.dp),
            )
        }
    }
}

@Composable
fun PendingConfirmationCard(
    step: AgentStepUi,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("confirmation_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = SurfaceElevated,
        ),
        border = BorderStroke(1.2.dp, ChampagneGold.copy(alpha = 0.7f)),
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            VioletSoft.copy(alpha = 0.45f),
                            SurfaceElevated,
                        ),
                    ),
                )
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = ChampagneGold,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "নিরাপত্তা নিশ্চিতকরণ প্রয়োজন",
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampagneGold,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = step.confirmationPromptBn ?: "আপনি কি '${step.titleBn}' কাজটি সম্পন্ন করার অনুমতি দিচ্ছেন?",
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary,
            )
            if (step.arguments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                val details = step.arguments.entries.joinToString(" • ") { (k, v) ->
                    "$k: ${v.toString().trim('"')}"
                }
                Text(
                    text = details,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cancel_action_button"),
                    border = BorderStroke(1.dp, GlassBorder),
                ) {
                    Text("বাতিল করুন", color = TextSecondary)
                }
                Button(
                    onClick = onConfirm,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("confirm_action_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChampagneGold,
                        contentColor = SurfaceDark,
                    ),
                ) {
                    Text("নিশ্চিত করুন", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
