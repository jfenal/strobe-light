package org.fenal.strobelight

import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraManager
import android.os.Process
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.locks.LockSupport

data class StrobeReading(val measuredHz: Double?, val jitterRangeHz: ClosedFloatingPointRange<Double>?)

class StrobeEngine(
    private val cameraManager: CameraManager,
    private val cameraId: String,
    private val onReading: (StrobeReading) -> Unit,
    private val onError: () -> Unit,
) {
    @Volatile private var currentTarget: TargetFrequency? = null
    private var thread: Thread? = null
    private val generation = AtomicLong(0)

    val isRunning: Boolean get() = thread != null

    fun start(initial: TargetFrequency) {
        if (thread != null) return
        currentTarget = initial
        val myGeneration = generation.incrementAndGet()
        val loopThread = Thread({ runLoop(myGeneration) }, "StrobeEngine")
        thread = loopThread
        loopThread.start()
    }

    fun retarget(target: TargetFrequency) {
        currentTarget = target
    }

    fun stop() {
        generation.incrementAndGet()
        thread?.let {
            LockSupport.unpark(it)
            it.join(500)
        }
        thread = null
        safeSetTorch(false)
    }

    private fun runLoop(myGeneration: Long) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_DISPLAY)

        val tracker = MeasuredFrequencyTracker()
        val uiUpdateIntervalNanos = 200_000_000L
        var lastUiUpdateNanos = 0L

        val initialTarget = currentTarget ?: return
        var appliedHalfPeriodNanos = initialTarget.halfPeriodNanos
        val anchor = PhaseAnchor(startNanos = System.nanoTime(), halfPeriodNanos = appliedHalfPeriodNanos)

        while (generation.get() == myGeneration) {
            val target = currentTarget ?: continue
            if (target.halfPeriodNanos != appliedHalfPeriodNanos) {
                appliedHalfPeriodNanos = target.halfPeriodNanos
                anchor.retarget(System.nanoTime(), appliedHalfPeriodNanos)
            }

            if (!safeSetTorch(true)) {
                onError()
                return
            }
            val now = System.nanoTime()
            tracker.recordCycleStart(now)
            if (now - lastUiUpdateNanos >= uiUpdateIntervalNanos) {
                lastUiUpdateNanos = now
                onReading(StrobeReading(tracker.measuredHz(), tracker.jitterRangeHz()))
            }
            sleepUntil(anchor.next(now))
            if (generation.get() != myGeneration) break

            if (!safeSetTorch(false)) {
                onError()
                return
            }
            sleepUntil(anchor.next(System.nanoTime()))
        }

        safeSetTorch(false)
    }

    private fun safeSetTorch(enabled: Boolean): Boolean =
        try {
            cameraManager.setTorchMode(cameraId, enabled)
            true
        } catch (e: CameraAccessException) {
            false
        } catch (e: IllegalArgumentException) {
            false
        }

    private fun sleepUntil(deadlineNanos: Long) {
        val remaining = deadlineNanos - System.nanoTime()
        if (remaining > 0) {
            LockSupport.parkNanos(remaining)
        }
    }
}
