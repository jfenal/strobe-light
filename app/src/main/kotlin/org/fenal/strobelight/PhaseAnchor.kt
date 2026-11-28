package org.fenal.strobelight

class PhaseAnchor(startNanos: Long, private var halfPeriodNanos: Long) {
    private var currentDeadline: Long = startNanos

    fun next(): Long {
        currentDeadline += halfPeriodNanos
        return currentDeadline
    }

    fun retarget(nowNanos: Long, newHalfPeriodNanos: Long) {
        halfPeriodNanos = newHalfPeriodNanos
        currentDeadline = nowNanos
    }
}
