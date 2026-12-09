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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PlasmaCyan
import com.example.ui.viewmodel.OrbVisualState
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MasterLogoBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        Canvas(modifier = Modifier.size(34.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * 0.44f
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(NeonPurple, ElectricBlue, PlasmaCyan, NeonPurple)
                ),
                radius = radius,
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )
            // Geometric 'M' monogram inside the glowing ring
            val w = size.width
            val h = size.height
            val mPath = Path().apply {
                moveTo(w * 0.28f, h * 0.68f)
                lineTo(w * 0.28f, h * 0.32f)
                lineTo(w * 0.50f, h * 0.54f)
                lineTo(w * 0.72f, h * 0.32f)
                lineTo(w * 0.72f, h * 0.68f)
            }
            drawPath(
                path = mPath,
                brush = Brush.linearGradient(listOf(PlasmaCyan, NeonPurple)),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "MASTER AI",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
fun MasterAiOrb(
    orbState: OrbVisualState,
    rmsLevel: Float,
    isOnline: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    orbSize: Dp = 220.dp
) {
    val infinite = rememberInfiniteTransition(label = "orb_transition")

    val primaryRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (orbState) {
                    OrbVisualState.THINKING -> 2200
                    OrbVisualState.LISTENING -> 3400
                    OrbVisualState.SPEAKING -> 3000
                    OrbVisualState.IDLE -> 8000
                },
                easing = LinearEasing
            )
        ),
        label = "primary_rotation"
    )

    val secondaryRotation by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (orbState == OrbVisualState.THINKING) 1800 else 6500,
                easing = LinearEasing
            )
        ),
        label = "secondary_rotation"
    )

    val breathingScale by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (orbState) {
                    OrbVisualState.LISTENING -> 650
                    OrbVisualState.SPEAKING -> 500
                    OrbVisualState.THINKING -> 750
                    OrbVisualState.IDLE -> 2200
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathing_scale"
    )

    val audioBoost by animateFloatAsState(
        targetValue = if (orbState == OrbVisualState.LISTENING) rmsLevel * 0.16f else 0f,
        animationSpec = spring(),
        label = "audio_boost"
    )

    val stateDesc = when (orbState) {
        OrbVisualState.IDLE -> "Tap MASTER AI orb to start speaking"
        OrbVisualState.LISTENING -> "MASTER AI is listening. Tap to stop"
        OrbVisualState.THINKING -> "MASTER AI is thinking"
        OrbVisualState.SPEAKING -> "MASTER AI is speaking. Tap to interrupt"
    }

    Box(
        modifier = modifier
            .size(orbSize)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .testTag("ai_orb_button")
            .semantics { contentDescription = stateDesc }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f
            val scale = breathingScale + audioBoost

            val corePurple = if (isOnline) NeonPurple else Color(0xFF6366F1)
            val coreCyan = if (isOnline) PlasmaCyan else Color(0xFF38BDF8)
            val coreBlue = ElectricBlue

            // Outer radial cosmic halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        corePurple.copy(alpha = if (orbState == OrbVisualState.IDLE) 0.34f else 0.56f),
                        coreBlue.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR
                ),
                radius = maxR,
                center = center
            )

            // Secondary harmonic ring for Listening / Speaking
            if (orbState == OrbVisualState.LISTENING || orbState == OrbVisualState.SPEAKING) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(coreCyan.copy(alpha = 0.7f), corePurple.copy(alpha = 0.2f), coreCyan.copy(alpha = 0.7f))
                    ),
                    radius = maxR * 0.84f * scale,
                    center = center,
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }

            // Rotating plasma ring 1
            rotate(degrees = primaryRotation, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(coreCyan, coreBlue, corePurple, coreCyan)
                    ),
                    startAngle = 0f,
                    sweepAngle = 290f,
                    useCenter = false,
                    topLeft = Offset(center.x - maxR * 0.68f * scale, center.y - maxR * 0.68f * scale),
                    size = androidx.compose.ui.geometry.Size(maxR * 1.36f * scale, maxR * 1.36f * scale),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Counter-rotating plasma ring 2
            rotate(degrees = secondaryRotation, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(corePurple, coreCyan, coreBlue, corePurple)
                    ),
                    startAngle = 35f,
                    sweepAngle = 240f,
                    useCenter = false,
                    topLeft = Offset(center.x - maxR * 0.56f * scale, center.y - maxR * 0.56f * scale),
                    size = androidx.compose.ui.geometry.Size(maxR * 1.12f * scale, maxR * 1.12f * scale),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Orbiting thinking sparks
            if (orbState == OrbVisualState.THINKING) {
                val orbitR = maxR * 0.76f
                for (i in 0 until 4) {
                    val angleRad = Math.toRadians((primaryRotation + i * 90.0))
                    val px = center.x + (orbitR * cos(angleRad)).toFloat()
                    val py = center.y + (orbitR * sin(angleRad)).toFloat()
                    drawCircle(
                        color = if (i % 2 == 0) coreCyan else corePurple,
                        radius = 4.5.dp.toPx(),
                        center = Offset(px, py)
                    )
                }
            }

            // Inner glowing glass core
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coreCyan.copy(alpha = 0.85f),
                        coreBlue.copy(alpha = 0.72f),
                        corePurple.copy(alpha = 0.90f),
                        Color(0xFF0A1024)
                    ),
                    center = Offset(center.x - maxR * 0.1f, center.y - maxR * 0.12f),
                    radius = maxR * 0.50f * scale
                ),
                radius = maxR * 0.46f * scale,
                center = center
            )
        }

        // Center icon indicator inside the orb
        Icon(
            imageVector = when (orbState) {
                OrbVisualState.IDLE -> Icons.Rounded.Mic
                OrbVisualState.LISTENING -> Icons.Rounded.GraphicEq
                OrbVisualState.THINKING -> Icons.Rounded.Psychology
                OrbVisualState.SPEAKING -> Icons.Rounded.GraphicEq
            },
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.size(38.dp)
        )
    }
}
