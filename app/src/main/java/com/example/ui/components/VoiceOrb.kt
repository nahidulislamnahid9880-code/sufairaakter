package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.VoiceOrbState
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.VioletPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AnimatedVoiceOrb(
    orbState: VoiceOrbState,
    rmsNormalized: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    orbSize: Dp = 172.dp,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "sufaira_orb")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (orbState) {
                    VoiceOrbState.THINKING -> 2200
                    VoiceOrbState.LISTENING -> 4200
                    VoiceOrbState.SPEAKING -> 3200
                    else -> 8000
                },
                easing = LinearEasing,
            ),
        ),
        label = "orbit_angle",
    )

    val breathPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breath_phase",
    )

    val smoothRms by animateFloatAsState(
        targetValue = if (orbState == VoiceOrbState.LISTENING) rmsNormalized.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(stiffness = 280f),
        label = "rms_pulse",
    )

    val primaryGlow = when (orbState) {
        VoiceOrbState.IDLE -> VioletPrimary
        VoiceOrbState.LISTENING -> SapphireBlue
        VoiceOrbState.THINKING -> ChampagneGold
        VoiceOrbState.SPEAKING -> VioletPrimary
        VoiceOrbState.AWAITING_CONFIRMATION -> AmberWarning
    }
    val secondaryGlow = when (orbState) {
        VoiceOrbState.IDLE -> SapphireBlue
        VoiceOrbState.LISTENING -> VioletPrimary
        VoiceOrbState.THINKING -> VioletPrimary
        VoiceOrbState.SPEAKING -> ChampagneGold
        VoiceOrbState.AWAITING_CONFIRMATION -> ChampagneGold
    }

    val coreScale = when (orbState) {
        VoiceOrbState.LISTENING -> 1f + smoothRms * 0.14f + breathPhase * 0.03f
        VoiceOrbState.SPEAKING -> 1.02f + breathPhase * 0.08f
        VoiceOrbState.THINKING -> 0.98f + breathPhase * 0.05f
        else -> 0.97f + breathPhase * 0.03f
    }

    val actionDesc = when (orbState) {
        VoiceOrbState.LISTENING -> "শোনা বাতিল করতে ট্যাপ করুন"
        VoiceOrbState.SPEAKING -> "কথা থামাতে ট্যাপ করুন"
        else -> "সুফাইরার সাথে কথা বলতে ট্যাপ করুন"
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(orbSize)
            .minimumInteractiveComponentSize()
            .testTag("voice_orb_button")
            .semantics { contentDescription = actionDesc }
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.42f

            // Ambient cosmic radial glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.34f + breathPhase * 0.12f),
                        secondaryGlow.copy(alpha = 0.14f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = size.minDimension * 0.5f,
                ),
                radius = size.minDimension * 0.5f,
                center = center,
            )

            // Outer reactive audio ring
            val outerRingRadius = baseRadius * (1.02f + smoothRms * 0.16f + breathPhase * 0.04f)
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.85f),
                        secondaryGlow.copy(alpha = 0.7f),
                        ChampagneGold.copy(alpha = 0.65f),
                        primaryGlow.copy(alpha = 0.85f),
                    ),
                    center = center,
                ),
                radius = outerRingRadius,
                center = center,
                style = Stroke(width = if (orbState == VoiceOrbState.LISTENING) 4.dp.toPx() else 2.2.dp.toPx()),
            )

            // Rotating harmonic arc
            val arcRadius = baseRadius * 0.88f
            drawArc(
                brush = Brush.linearGradient(listOf(ChampagneGold, primaryGlow)),
                startAngle = orbitAngle,
                sweepAngle = if (orbState == VoiceOrbState.THINKING) 140f else 95f,
                useCenter = false,
                topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                size = androidx.compose.ui.geometry.Size(arcRadius * 2f, arcRadius * 2f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
            )

            drawArc(
                brush = Brush.linearGradient(listOf(secondaryGlow, ChampagneGold)),
                startAngle = orbitAngle + 180f,
                sweepAngle = if (orbState == VoiceOrbState.THINKING) 120f else 75f,
                useCenter = false,
                topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                size = androidx.compose.ui.geometry.Size(arcRadius * 2f, arcRadius * 2f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )

            // Orbiting star particles
            val rad1 = (orbitAngle * PI / 180.0).toFloat()
            val dotPos1 = Offset(
                center.x + cos(rad1) * outerRingRadius,
                center.y + sin(rad1) * outerRingRadius,
            )
            drawCircle(color = ChampagneGold, radius = 3.5.dp.toPx(), center = dotPos1)

            val rad2 = ((orbitAngle + 180f) * PI / 180.0).toFloat()
            val dotPos2 = Offset(
                center.x + cos(rad2) * outerRingRadius,
                center.y + sin(rad2) * outerRingRadius,
            )
            drawCircle(color = SapphireBlue, radius = 3.dp.toPx(), center = dotPos2)
        }

        // Inner pearl core image
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(orbSize * 0.56f)
                .scale(coreScale)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.5.dp, primaryGlow.copy(alpha = 0.65f), CircleShape),
        ) {
            Image(
                painter = painterResource(id = R.drawable.sufaira_emblem_1796895953274),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
