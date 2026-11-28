package org.fenal.strobelight

import android.Manifest
import android.content.pm.PackageManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.view.WindowManager
import java.io.File
import java.io.IOException
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.fenal.strobelight.ui.StrobeScreen
import org.fenal.strobelight.ui.theme.StrobeLightTheme

private fun findFlashCameraId(cameraManager: CameraManager): String? =
    try {
        cameraManager.cameraIdList.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    } catch (e: CameraAccessException) {
        null
    }

class MainActivity : ComponentActivity() {
    private var engine: StrobeEngine? = null
    private var isRunningState: ((Boolean) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val cameraManager = getSystemService(CAMERA_SERVICE) as CameraManager
        val cameraId = findFlashCameraId(cameraManager)

        setContent {
            var unitsHz by rememberSaveable { mutableStateOf(50) }
            var hundredthsHz by rememberSaveable { mutableStateOf(0) }
            var frequencyText by rememberSaveable { mutableStateOf("50.00") }
            var measuredHz by remember { mutableStateOf<Double?>(null) }
            var jitterRangeHz by remember { mutableStateOf<ClosedFloatingPointRange<Double>?>(null) }
            var isRunning by remember { mutableStateOf(false) }
            var cameraError by remember { mutableStateOf(false) }
            var liveReadoutEnabled by rememberSaveable { mutableStateOf(true) }
            var runStats by remember { mutableStateOf(RunStats()) }
            var latencyHistoryMs by remember { mutableStateOf<List<Double>>(emptyList()) }
            var lastRunSummary by remember { mutableStateOf<String?>(null) }
            // Updated on every reading regardless of liveReadoutEnabled — a plain write nothing
            // reads during composition, so it costs nothing until Stop reveals it below.
            val lastReading = remember { mutableStateOf<StrobeReading?>(null) }
            val systemDarkTheme = isSystemInDarkTheme()
            var isDarkTheme by rememberSaveable { mutableStateOf(systemDarkTheme) }
            var permissionGranted by remember {
                mutableStateOf(
                    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                )
            }

            isRunningState = { isRunning = it }

            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted -> permissionGranted = granted }

            val strobeEngine = remember(cameraId) {
                cameraId?.let { id ->
                    StrobeEngine(
                        cameraManager = cameraManager,
                        cameraId = id,
                        onReading = { reading ->
                            // Always accumulate into the window/stats — Stop reveals these
                            // regardless of the toggle. Only push to the live Compose state
                            // (causing a recomposition) when the readout toggle is on; that's
                            // the cost/benefit the toggle exists to let the user choose.
                            reading.measuredHz?.let { runStats.record(it) }
                            reading.latencyHistoryNanos.takeIf { it.isNotEmpty() }
                                ?.let { runStats.recordLatency(it.average() / 1_000_000.0) }
                            lastReading.value = reading
                            if (liveReadoutEnabled) {
                                measuredHz = reading.measuredHz
                                jitterRangeHz = reading.jitterRangeHz
                            }
                        },
                        onError = {
                            cameraError = true
                            isRunning = false
                        },
                    )
                }
            }
            engine = strobeEngine

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        val stillGranted = ContextCompat.checkSelfPermission(
                            this@MainActivity,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        permissionGranted = stillGranted
                        if (!stillGranted && isRunning) {
                            strobeEngine?.stop()
                            isRunning = false
                        }
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            StrobeLightTheme(darkTheme = isDarkTheme) {
                StrobeScreen(
                    state = StrobeUiState(
                        unitsHz = unitsHz,
                        hundredthsHz = hundredthsHz,
                        frequencyText = frequencyText,
                        measuredHz = measuredHz,
                        jitterRangeHz = jitterRangeHz,
                        isRunning = isRunning,
                        permissionGranted = permissionGranted,
                        torchAvailable = cameraId != null,
                        cameraError = cameraError,
                        isDarkTheme = isDarkTheme,
                        liveReadoutEnabled = liveReadoutEnabled,
                        recentHistory = runStats.history,
                        latencyHistoryMs = latencyHistoryMs,
                        lastRunSummary = lastRunSummary,
                    ),
                    onUnitsChange = { newUnits ->
                        unitsHz = newUnits
                        frequencyText = "%d.%02d".format(newUnits, hundredthsHz)
                        if (isRunning) strobeEngine?.retarget(TargetFrequency(newUnits, hundredthsHz))
                    },
                    onHundredthsChange = { newHundredths ->
                        hundredthsHz = newHundredths
                        frequencyText = "%d.%02d".format(unitsHz, newHundredths)
                        if (isRunning) strobeEngine?.retarget(TargetFrequency(unitsHz, newHundredths))
                    },
                    onFrequencyTextChange = { newText ->
                        frequencyText = newText
                        parseFrequencyInput(newText)?.let { parsed ->
                            unitsHz = parsed.unitsHz
                            hundredthsHz = parsed.hundredthsHz
                            if (isRunning) strobeEngine?.retarget(parsed)
                        }
                    },
                    onStartStopClick = {
                        if (isRunning) {
                            strobeEngine?.stop()
                            isRunning = false
                            setKeepScreenOn(false)
                            // Reveal the final chart even if readout was off during the run.
                            lastReading.value?.let { reading ->
                                measuredHz = reading.measuredHz
                                jitterRangeHz = reading.jitterRangeHz
                                latencyHistoryMs = reading.latencyHistoryNanos.map { it / 1_000_000.0 }
                            }
                            val targetHz = unitsHz + hundredthsHz / 100.0
                            lastRunSummary = buildString {
                                append("Last run: ")
                                append(runStats.averageHz?.let { "avg %.2f Hz".format(it) } ?: "no data")
                                runStats.minimumHz?.let { append(", min %.2f".format(it)) }
                                runStats.maximumHz?.let { append(", max %.2f".format(it)) }
                                append(" (${runStats.readingCount} readings)")
                            }
                            persistRunReport(targetHz, runStats)
                        } else {
                            cameraError = false
                            runStats = RunStats()
                            latencyHistoryMs = emptyList()
                            lastRunSummary = null
                            lastReading.value = null
                            strobeEngine?.start(TargetFrequency(unitsHz, hundredthsHz))
                            isRunning = true
                            setKeepScreenOn(true)
                        }
                    },
                    onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    onToggleTheme = { isDarkTheme = !isDarkTheme },
                    onToggleLiveReadout = { liveReadoutEnabled = !liveReadoutEnabled },
                )
            }
        }
    }

    private fun persistRunReport(targetHz: Double, stats: RunStats) {
        try {
            val dir = getExternalFilesDir(null) ?: return
            val file = File(dir, "strobe_run_${System.currentTimeMillis()}.csv")
            file.writeText(formatRunReport(targetHz, stats))
        } catch (e: IOException) {
            // Best-effort — a failed save shouldn't block stopping the strobe.
        }
    }

    private fun setKeepScreenOn(keepOn: Boolean) {
        if (keepOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    override fun onPause() {
        super.onPause()
        if (engine?.isRunning == true) {
            engine?.stop()
            isRunningState?.invoke(false)
            setKeepScreenOn(false)
        }
    }
}
