package org.fenal.strobelight

data class StrobeUiState(
    val unitsHz: Int,
    val hundredthsHz: Int,
    val measuredHz: Double?,
    val isRunning: Boolean,
    val permissionGranted: Boolean,
    val torchAvailable: Boolean,
)
