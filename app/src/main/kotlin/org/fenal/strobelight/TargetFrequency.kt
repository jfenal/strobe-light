package org.fenal.strobelight

data class TargetFrequency(val unitsHz: Int, val hundredthsHz: Int) {
    init {
        require(unitsHz in 1..100) { "unitsHz must be in 1..100, was $unitsHz" }
        require(hundredthsHz in 0..99) { "hundredthsHz must be in 0..99, was $hundredthsHz" }
    }

    val hz: Double get() = unitsHz + hundredthsHz / 100.0

    val halfPeriodNanos: Long get() = (1_000_000_000.0 / hz / 2).toLong()
}
