package org.fenal.strobelight

data class StrobeUiState(
    val unitsHz: Int,
    val hundredthsHz: Int,
    val frequencyText: String,
    val measuredHz: Double?,
    val jitterRangeHz: ClosedFloatingPointRange<Double>?,
    val isRunning: Boolean,
    val permissionGranted: Boolean,
    val torchAvailable: Boolean,
    val cameraError: Boolean,
    val isDarkTheme: Boolean,
    val liveReadoutEnabled: Boolean,
    val recentHistory: List<Double>,
    val latencyHistoryMs: List<Double>,
    val lastRunSummary: String?,
)
