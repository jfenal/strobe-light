package org.fenal.strobelight

import android.Manifest
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import org.fenal.strobelight.ui.StrobeScreen
import org.fenal.strobelight.ui.theme.StrobeLightTheme

private fun findFlashCameraId(cameraManager: CameraManager): String? =
    cameraManager.cameraIdList.firstOrNull { id ->
        cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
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
            var measuredHz by remember { mutableStateOf<Double?>(null) }
            var isRunning by remember { mutableStateOf(false) }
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
                    StrobeEngine(cameraManager, id) { measuredHz = it }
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

            StrobeLightTheme {
                StrobeScreen(
                    state = StrobeUiState(
                        unitsHz = unitsHz,
                        hundredthsHz = hundredthsHz,
                        measuredHz = measuredHz,
                        isRunning = isRunning,
                        permissionGranted = permissionGranted,
                        torchAvailable = cameraId != null,
                    ),
                    onUnitsChange = { newUnits ->
                        unitsHz = newUnits
                        if (isRunning) strobeEngine?.retarget(TargetFrequency(newUnits, hundredthsHz))
                    },
                    onHundredthsChange = { newHundredths ->
                        hundredthsHz = newHundredths
                        if (isRunning) strobeEngine?.retarget(TargetFrequency(unitsHz, newHundredths))
                    },
                    onStartStopClick = {
                        if (isRunning) {
                            strobeEngine?.stop()
                            isRunning = false
                        } else {
                            strobeEngine?.start(TargetFrequency(unitsHz, hundredthsHz))
                            isRunning = true
                        }
                    },
                    onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        engine?.stop()
        isRunningState?.invoke(false)
    }
}
