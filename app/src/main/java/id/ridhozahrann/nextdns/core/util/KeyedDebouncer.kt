package id.ridhozahrann.nextdns.core.util

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Debounces repeated operations per key (e.g. rapid switch taps) to avoid HTTP 429.
 */
class KeyedDebouncer(
    private val scope: CoroutineScope,
    private val delayMillis: Long = 350L,
) {
    private val jobs = mutableMapOf<String, Job>()

    fun run(key: String, block: suspend () -> Unit) {
        jobs.remove(key)?.cancel()
        jobs[key] = scope.launch {
            delay(delayMillis)
            jobs.remove(key)
            block()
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
