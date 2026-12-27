package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.R
import com.example.data.CallMode
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.NeonPink
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.SolarGold
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private data class WaveBand(
    val strands: Int,
    val freq: Float,
    val speed: Float,
    val phase: Float,
    val amp: Float,
    val spread: Float,
    val colors: List<Color>
)

private data class CrestParticle(
    val u: Float,
    val bandIndex: Int,
    val jitter: Float,
    val size: Float,
    val speed: Float,
    val phase: Float,
    val color: Color
)

private val WAVE_BANDS = listOf(
    WaveBand(12, 2.25f, 1.02f, 0.0f, 0.64f, 0.28f, listOf(ElectricCyan, SapphireBlue, LuminousViolet, NeonPink, SolarGold)),
    WaveBand(14, 3.10f, -0.88f, 1.15f, 0.78f, 0.34f, listOf(NeonPink, SolarGold, ElectricCyan, SapphireBlue, LuminousViolet)),
    WaveBand(14, 2.68f, 1.28f, 2.35f, 0.90f, 0.38f, listOf(SapphireBlue, LuminousViolet, NeonPink, SolarGold, ElectricCyan)),
    WaveBand(10, 3.55f, -1.16f, 3.60f, 0.66f, 0.24f, listOf(SolarGold, NeonPink, LuminousViolet, SapphireBlue, ElectricCyan)),
    WaveBand(10, 1.92f, 0.74f, 4.85f, 0.50f, 0.22f, listOf(ElectricCyan, SapphireBlue, LuminousViolet, NeonPink)),
    WaveBand(10, 4.10f, 0.96f, 5.70f, 0.42f, 0.18f, listOf(SapphireBlue, ElectricCyan, SolarGold, NeonPink))
)

/**
 * Multi-strand iridescent sine-wave ribbon canvas inspired by the Largus AI obsidian stage.
 * Reacts smoothly in real time to both live microphone RMS and Koda's streaming voice PCM RMS.
 */
@Composable
fun IridescentWaveCanvas(
    callActive: Boolean,
    callMode: CallMode,
    micLevel: Float,
    outputLevel: Float,
    intensity: Float,
    reducedMotion: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val particles = remember {
        var seed = 1337L
        fun nextRand(): Float {
            seed = (seed * 16807L) % 2147483647L
            return seed.toFloat() / 2147483647f
        }
        val palette = listOf(ElectricCyan, SapphireBlue, LuminousViolet, NeonPink, SolarGold)
        List(96) {
            CrestParticle(
                u = 0.08f + nextRand() * 0.84f,
                bandIndex = (nextRand() * WAVE_BANDS.size).toInt().coerceIn(0, WAVE_BANDS.lastIndex),
                jitter = (nextRand() - 0.5f) * 0.12f,
                size = 1.4f + nextRand() * 2.4f,
                speed = 0.45f + nextRand() * 1.25f,
                phase = nextRand() * (PI * 2.0).toFloat(),
                color = palette[(nextRand() * palette.size).toInt().coerceIn(0, palette.lastIndex)]
            )
        }
    }

    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var smoothedEnergy by remember { mutableFloatStateOf(0.55f) }
    var smoothedSpeed by remember { mutableFloatStateOf(0.75f) }

    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            elapsedSec = (now - startNanos) / 1_000_000_000f
        }
    }

    val targetEnergy: Float
    val targetSpeed: Float
    when {
        !callActive || callMode == CallMode.ENDED || callMode == CallMode.ERROR -> {
            targetEnergy = 0.24f
            targetSpeed = 0.22f
        }
        callMode == CallMode.SPEAKING -> {
            val vocalPulse = (0.45f + 0.55f * sin(elapsedSec * 7.2f) * cos(elapsedSec * 2.8f)).coerceIn(0f, 1f)
            val driven = maxOf(outputLevel, vocalPulse * 0.55f)
            targetEnergy = 0.70f + driven * 0.48f
            targetSpeed = 1.35f + driven * 0.55f
        }
        callMode == CallMode.CONNECTING || callMode == CallMode.THINKING -> {
            targetEnergy = 0.65f + 0.14f * sin(elapsedSec * 4.8f)
            targetSpeed = 1.85f
        }
        callMode == CallMode.MUTED -> {
            targetEnergy = 0.36f
            targetSpeed = 0.38f
        }
        else -> {
            val gentle = 0.16f * (0.5f + 0.5f * sin(elapsedSec * 3.4f))
            val driven = maxOf(micLevel, gentle)
            targetEnergy = 0.68f + driven * 0.44f
            targetSpeed = 0.92f + micLevel * 0.95f
        }
    }

    smoothedEnergy += (targetEnergy - smoothedEnergy) * 0.10f
    smoothedSpeed += (targetSpeed - smoothedSpeed) * 0.08f

    val waveCd = stringResource(R.string.cd_waveform)
    val reusablePath = remember { Path() }

    Box(
        modifier = modifier
            .testTag("iridescent_wave_canvas")
            .semantics { contentDescription = waveCd }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onTap
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val midY = h * 0.5f
            val motionFactor = if (reducedMotion) 0.18f else 1f
            val t = elapsedSec * smoothedSpeed * motionFactor
            val maxAmp = h * 0.40f * smoothedEnergy * intensity.coerceIn(0.5f, 1.6f)
            val samples = 110
            val twoPi = (PI * 2.0).toFloat()

            for (band in WAVE_BANDS) {
                val grad = Brush.horizontalGradient(colors = band.colors, startX = 0f, endX = w)

                // Soft additive bloom ribbon pass
                reusablePath.reset()
                for (i in 0..samples) {
                    val u = i.toFloat() / samples
                    val env = sin(PI * u).toFloat().coerceAtLeast(0f).pow(1.6f)
                    val y = midY + sin(u * twoPi * band.freq + t * band.speed + band.phase) * maxAmp * band.amp * env
                    if (i == 0) reusablePath.moveTo(u * w, y) else reusablePath.lineTo(u * w, y)
                }
                drawPath(
                    path = reusablePath,
                    brush = grad,
                    alpha = (0.14f + smoothedEnergy * 0.08f).coerceIn(0.08f, 0.30f),
                    style = Stroke(width = (h * 0.055f).coerceAtLeast(10f), cap = StrokeCap.Round),
                    blendMode = BlendMode.Plus
                )

                // Fine phase-offset luminous filaments
                for (s in 0 until band.strands) {
                    val strandOffset = ((s.toFloat() / (band.strands - 1)) - 0.5f) * 2f
                    val phaseShift = strandOffset * band.spread * 2.35f
                    val ampScale = 1f - abs(strandOffset) * 0.46f
                    val alpha = ((1f - abs(strandOffset) * 0.70f) * (0.30f + smoothedEnergy * 0.24f)).coerceIn(0.05f, 0.85f)
                    val strokeW = if (s == band.strands / 2) 2.2f else 1.25f

                    reusablePath.reset()
                    for (i in 0..samples) {
                        val u = i.toFloat() / samples
                        val env = sin(PI * u).toFloat().coerceAtLeast(0f).pow(1.6f)
                        val w1 = sin(u * twoPi * band.freq + t * band.speed + band.phase + phaseShift)
                        val w2 = cos(u * twoPi * (band.freq * 0.5f) - t * band.speed * 0.42f + band.phase) * 0.14f
                        val y = midY + (w1 + w2) * maxAmp * band.amp * ampScale * env
                        if (i == 0) reusablePath.moveTo(u * w, y) else reusablePath.lineTo(u * w, y)
                    }
                    drawPath(
                        path = reusablePath,
                        brush = grad,
                        alpha = alpha,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        blendMode = BlendMode.Plus
                    )
                }
            }

            // Shimmer crest micro-particles
            for (p in particles) {
                val band = WAVE_BANDS[p.bandIndex]
                val env = sin(PI * p.u).toFloat().coerceAtLeast(0f).pow(1.6f)
                val sVal = sin(p.u * twoPi * band.freq + t * band.speed + band.phase)
                val crestBias = abs(sVal).pow(1.3f)
                val sparkle = (0.35f + 0.65f * sin(elapsedSec * p.speed * 2.8f + p.phase)) * crestBias
                if (sparkle < 0.24f) continue

                val px = p.u * w
                val py = midY + sVal * maxAmp * band.amp * env + p.jitter * h * env
                drawCircle(
                    color = p.color,
                    radius = p.size,
                    center = Offset(px, py),
                    alpha = (sparkle * (0.45f + smoothedEnergy * 0.35f)).coerceIn(0.1f, 0.9f),
                    blendMode = BlendMode.Plus
                )
            }

            // Luminous horizontal core axis
            val axisBrush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.0f to ElectricCyan.copy(alpha = 0f),
                    0.2f to ElectricCyan.copy(alpha = 0.28f),
                    0.5f to Color.White.copy(alpha = 0.50f),
                    0.8f to NeonPink.copy(alpha = 0.28f),
                    1.0f to SapphireBlue.copy(alpha = 0f)
                ),
                startX = 0f,
                endX = w
            )
            drawLine(
                brush = axisBrush,
                start = Offset(0f, midY),
                end = Offset(w, midY),
                strokeWidth = 1.6f,
                alpha = 0.48f,
                blendMode = BlendMode.Plus
            )
        }
    }
}
