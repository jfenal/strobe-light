package org.fenal.strobelight

import android.hardware.camera2.CameraManager
import java.util.concurrent.locks.LockSupport

class StrobeEngine(
    private val cameraManager: CameraManager,
    private val cameraId: String,
    private val onMeasuredHz: (Double?) -> Unit,
) {
    @Volatile private var running = false
    @Volatile private var currentTarget: TargetFrequency? = null
    private var thread: Thread? = null
    private val tracker = MeasuredFrequencyTracker()

    fun start(initial: TargetFrequency) {
        if (running) return
        currentTarget = initial
        running = true
        val loopThread = Thread(::runLoop, "StrobeEngine")
        thread = loopThread
        loopThread.start()
    }

    fun retarget(target: TargetFrequency) {
        currentTarget = target
    }

    fun stop() {
        running = false
        thread?.join(500)
        thread = null
        cameraManager.setTorchMode(cameraId, false)
    }

    private fun runLoop() {
        val initialTarget = currentTarget ?: return
        var appliedHalfPeriodNanos = initialTarget.halfPeriodNanos
        val anchor = PhaseAnchor(startNanos = System.nanoTime(), halfPeriodNanos = appliedHalfPeriodNanos)

        while (running) {
            val target = currentTarget ?: continue
            if (target.halfPeriodNanos != appliedHalfPeriodNanos) {
                appliedHalfPeriodNanos = target.halfPeriodNanos
                anchor.retarget(System.nanoTime(), appliedHalfPeriodNanos)
            }

            cameraManager.setTorchMode(cameraId, true)
            tracker.recordCycleStart(System.nanoTime())
            onMeasuredHz(tracker.measuredHz())
            sleepUntil(anchor.next())
            if (!running) break

            cameraManager.setTorchMode(cameraId, false)
            sleepUntil(anchor.next())
        }

        cameraManager.setTorchMode(cameraId, false)
    }

    private fun sleepUntil(deadlineNanos: Long) {
        val remaining = deadlineNanos - System.nanoTime()
        if (remaining > 0) {
            LockSupport.parkNanos(remaining)
        }
    }
}
