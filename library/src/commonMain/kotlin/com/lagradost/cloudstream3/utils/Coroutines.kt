package com.lagradost.cloudstream3.utils

import androidx.annotation.AnyThread
import androidx.annotation.MainThread
import com.lagradost.cloudstream3.mvvm.logError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AnyThread
expect fun runOnMainThreadNative(@MainThread work: () -> Unit)

expect val workerDispatcher: CoroutineDispatcher

object Coroutines {
    fun <T> T.main(work: suspend (T) -> Unit): Job {
        val value = this
        return CoroutineScope(Dispatchers.Main).launch {
            work(value)
        }
    }

    fun <T> T.ioSafe(work: suspend CoroutineScope.(T) -> Unit): Job {
        val value = this
        return CoroutineScope(workerDispatcher).launch {
            try {
                work(value)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                logError(e)
            }
        }
    }

    suspend fun <T, V> T.ioWork(work: suspend CoroutineScope.(T) -> V): V {
        val value = this
        return withContext(workerDispatcher) {
            work(value)
        }
    }

    suspend fun <T, V> T.ioWorkSafe(work: suspend CoroutineScope.(T) -> V): V? {
        val value = this
        return withContext(workerDispatcher) {
            try {
                work(value)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                logError(e)
                null
            }
        }
    }

    suspend fun <T, V> T.mainWork(work: suspend CoroutineScope.(T) -> V): V {
        val value = this
        return withContext(Dispatchers.Main) {
            work(value)
        }
    }

    @AnyThread
    fun runOnMainThread(@MainThread work: () -> Unit) {
        runOnMainThreadNative(work)
    }

    fun <T> threadSafeListOf(vararg items: T): MutableList<T> {
        return atomicListOf(*items)
    }

    fun <T> atomicListOf(vararg items: T): AtomicMutableList<T> {
        return AtomicMutableList(items.toMutableList())
    }
}
