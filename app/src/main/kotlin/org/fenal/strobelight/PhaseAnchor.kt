package org.fenal.strobelight

class PhaseAnchor(startNanos: Long, private var halfPeriodNanos: Long) {
    private var currentDeadline: Long = startNanos

    fun next(nowNanos: Long): Long {
        val candidate = currentDeadline + halfPeriodNanos
        currentDeadline = if (candidate < nowNanos) nowNanos + halfPeriodNanos else candidate
        return currentDeadline
    }

    fun retarget(nowNanos: Long, newHalfPeriodNanos: Long) {
        halfPeriodNanos = newHalfPeriodNanos
        currentDeadline = nowNanos
    }
}
