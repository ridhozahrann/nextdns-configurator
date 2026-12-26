package id.ridhozahrann.nextdns.core.util

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.job
import kotlinx.coroutines.launch

/**
 * Debounces repeated operations per key (e.g. rapid switch taps) to avoid HTTP 429.
 * Serialized operations wait for the current operation without cancelling it.
 */
class KeyedDebouncer(
    private val scope: CoroutineScope,
    private val delayMillis: Long = 350L,
) {
    private val jobs = mutableMapOf<String, Job>()
    private val runningJobs = mutableMapOf<String, Job>()

    fun run(key: String, serialize: Boolean = false, block: suspend () -> Unit) {
        jobs.remove(key)?.cancel()
        jobs[key] = scope.launch {
            delay(delayMillis)
            if (serialize) runningJobs[key]?.join()
            jobs.remove(key)
            if (serialize) runningJobs[key] = coroutineContext.job
            try {
                block()
            } finally {
                if (serialize) runningJobs.remove(key)
            }
        }
    }

    fun cancel(key: String) {
        jobs.remove(key)?.cancel()
    }

    fun cancelAll() {
        jobs.values.forEach { it.cancel() }
        jobs.clear()
    }
}
