package com.svartifoss.snfell.watch.view

import androidx.arch.core.executor.ArchTaskExecutor
import androidx.arch.core.executor.TaskExecutor
import org.junit.rules.ExternalResource

/** Lets a JVM test use LiveData, which otherwise looks for Android's main thread. */
class LiveDataWithoutAndroid : ExternalResource() {
    override fun before() = ArchTaskExecutor.getInstance().setDelegate(object : TaskExecutor() {
        override fun executeOnDiskIO(runnable: Runnable) = runnable.run()
        override fun postToMainThread(runnable: Runnable) = runnable.run()
        override fun isMainThread() = true
    })

    override fun after() = ArchTaskExecutor.getInstance().setDelegate(null)
}
