package com.svartifoss.snfell.watch.screenshots

import android.app.Instrumentation
import android.os.Looper
import android.util.Log
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** How long the pictures of a layout are waited for. */
internal object Patience {
    /**
     * Runs [work], and goes on without it after [minutes]. A layout that never stands still keeps the
     * main thread busy, and a test waits for that to be idle for ever.
     */
    fun within(minutes: Long, name: String, work: () -> Unit) {
        Log.w("Screenshots", "$name starts")
        var failure: Throwable? = null
        val worker = Thread { failure = runCatching(work).exceptionOrNull() }
        worker.start()
        worker.join(minutes * 60_000L)
        if (worker.isAlive) {
            failure = IllegalStateException("stuck at " + worker.stackTrace.take(12).joinToString(" < "))
            Log.w("Screenshots", "$name is stuck at " + worker.stackTrace.take(25).joinToString(" < "))
            repeat(4) {
                Log.w("Screenshots", "$name, the main thread is at " +
                        Looper.getMainLooper().thread.stackTrace.take(40).joinToString(" < "))
                Thread.sleep(300)
            }
            DeviceScreenshots.shell("input keyevent KEYCODE_HOME")
            worker.interrupt()
            worker.join(5_000)
        }
        failure?.let { throw it }
    }

    /** As `Instrumentation.waitForIdleSync`, for two seconds at most. */
    fun idle(instrumentation: Instrumentation) {
        val done = CountDownLatch(1)
        instrumentation.waitForIdle { done.countDown() }
        done.await(2, TimeUnit.SECONDS)
    }
}
