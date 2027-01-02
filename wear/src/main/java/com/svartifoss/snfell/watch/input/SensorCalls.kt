package com.svartifoss.snfell.watch.input

import android.os.Handler
import android.os.HandlerThread

/**
 * Where the app starts and stops listening to a sensor. Each of those calls waits for the sensor
 * service, which on a TicWatch once took so long that the whole app froze with it. They run one
 * after the other, so a listener is never stopped before it was started. What the sensors report
 * still arrives on the main thread.
 */
internal object SensorCalls {
    private val handler by lazy {
        Handler(HandlerThread("svartifoss-sensors").apply { start() }.looper)
    }

    fun post(call: () -> Unit) {
        handler.post(call)
    }
}
