package org.fenal.strobelight.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import org.fenal.strobelight.StrobeAccuracy
import org.fenal.strobelight.StrobeUiState
import org.fenal.strobelight.strobeAccuracy
import org.fenal.strobelight.ui.theme.StrobeLightTheme

private val GoodColor = Color(0xFF2E7D32)
private val OkColor = Color(0xFFEF6C00)
private val PoorColor = Color(0xFFC62828)

private fun StrobeAccuracy.toColor(): Color = when (this) {
    StrobeAccuracy.GOOD -> GoodColor
    StrobeAccuracy.OK -> OkColor
    StrobeAccuracy.POOR -> PoorColor
}

@Composable
fun StrobeScreen(
    state: StrobeUiState,
    onUnitsChange: (Int) -> Unit,
    onHundredthsChange: (Int) -> Unit,
    onFrequencyTextChange: (String) -> Unit,
    onStartStopClick: () -> Unit,
    onRequestPermission: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleLiveReadout: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onToggleLiveReadout) {
                    Text(if (state.liveReadoutEnabled) "📊 Readout On" else "📊 Readout Off")
                }
                TextButton(onClick = onToggleTheme) {
                    Text(if (state.isDarkTheme) "☀️ Day" else "🌙 Night")
                }
            }

            when {
                !state.permissionGranted -> {
                    Text("Strobe Light needs camera permission to control the flash.")
                    Button(onClick = onRequestPermission) {
                        Text("Grant camera permission")
                    }
                }

                !state.torchAvailable -> {
                    Text("This device has no flash.")
                }

                else -> {
                    val targetHz = state.unitsHz + state.hundredthsHz / 100.0
                    Text("Target: %.2f Hz".format(targetHz), style = MaterialTheme.typography.headlineSmall)
                    // The readout toggle only gates live updates while the light is running
                    // (on = updates each reading, off = placeholder, saving recomposition cost).
                    // Once stopped, the full result is always shown — Stop is an unconditional
                    // reveal, independent of what the toggle was set to during the run.
                    if (state.isRunning && !state.liveReadoutEnabled) {
                        Text("Measured: (shown after Stop)", style = MaterialTheme.typography.bodyMedium)
                        Text("Jitter: (shown after Stop)", style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text(
                            state.measuredHz?.let { "Measured: %.2f Hz".format(it) } ?: "Measured: --",
                            style = MaterialTheme.typography.bodyMedium,
                            color = state.measuredHz?.let { strobeAccuracy(targetHz, it).toColor() }
                                ?: MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            state.jitterRangeHz?.let { "Jitter: %.2f–%.2f Hz".format(it.start, it.endInclusive) } ?: "Jitter: --",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        // Charts are a post-run artifact only — drawing them live would
                        // itself be compositing work competing with the strobe thread.
                        if (!state.isRunning && state.recentHistory.size >= 2) {
                            Text("Measured Hz (recent)", style = MaterialTheme.typography.labelSmall)
                            Sparkline(state.recentHistory, modifier = Modifier.fillMaxWidth().height(48.dp))
                            Text("Call latency ms (recent)", style = MaterialTheme.typography.labelSmall)
                            Sparkline(state.latencyHistoryMs, modifier = Modifier.fillMaxWidth().height(32.dp))
                        }
                        if (!state.isRunning) {
                            state.lastRunSummary?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (state.cameraError) {
                        Text("Camera error — please try again.", style = MaterialTheme.typography.bodyMedium)
                    }

                    OutlinedTextField(
                        value = state.frequencyText,
                        onValueChange = onFrequencyTextChange,
                        label = { Text("Frequency (Hz)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                    )

                    Text("Whole Hz: ${state.unitsHz}")
                    Slider(
                        value = state.unitsHz.toFloat(),
                        onValueChange = { onUnitsChange(it.roundToInt()) },
                        valueRange = 1f..100f,
                        steps = 98,
                    )

                    Text("Hundredths of Hz: ${state.hundredthsHz}")
                    Slider(
                        value = state.hundredthsHz.toFloat(),
                        onValueChange = { onHundredthsChange(it.roundToInt()) },
                        valueRange = 0f..99f,
                        steps = 98,
                    )

                    Button(onClick = onStartStopClick) {
                        Text(if (state.isRunning) "Stop" else "Start")
                    }
                }
            }
        }
    }
}

@Composable
private fun Sparkline(values: List<Double>, modifier: Modifier = Modifier) {
    if (values.size < 2) return
    val minV = values.min()
    val maxV = values.max()
    val range = (maxV - minV).takeIf { it > 0.0 } ?: 1.0
    val lineColor = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier) {
        val stepX = size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { i, v ->
            val x = i * stepX
            val y = size.height - ((v - minV) / range * size.height).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = lineColor, style = Stroke(width = 4f))
    }
}

@Preview(showBackground = true)
@Composable
private fun StrobeScreenPreview() {
    StrobeLightTheme {
        StrobeScreen(
            state = StrobeUiState(
                unitsHz = 50,
                hundredthsHz = 0,
                frequencyText = "50.00",
                measuredHz = 49.8,
                jitterRangeHz = 48.9..50.6,
                isRunning = true,
                permissionGranted = true,
                torchAvailable = true,
                cameraError = false,
                isDarkTheme = false,
                liveReadoutEnabled = true,
                recentHistory = listOf(49.0, 50.2, 49.6, 50.8, 49.9),
                latencyHistoryMs = listOf(2.1, 2.4, 2.0, 3.1, 2.3),
                lastRunSummary = null,
            ),
            onUnitsChange = {},
            onHundredthsChange = {},
            onFrequencyTextChange = {},
            onStartStopClick = {},
            onRequestPermission = {},
            onToggleTheme = {},
            onToggleLiveReadout = {},
        )
    }
}
