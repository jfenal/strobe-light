package org.fenal.strobelight.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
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
            ),
            onUnitsChange = {},
            onHundredthsChange = {},
            onFrequencyTextChange = {},
            onStartStopClick = {},
            onRequestPermission = {},
            onToggleTheme = {},
        )
    }
}
