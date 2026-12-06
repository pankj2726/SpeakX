package com.example.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Bounds the number of simultaneously in-flight Gemini requests.
 *
 * ## Why this exists
 * `TutorAiRepository` fans every AI call straight into `Firebase.ai`. The ViewModel exposes
 * ~20 user-triggerable entry points (`lookupDictionary`, `submitGuidedTranslation`,
 * `askEnglishDoubt`, `polishWritingDraft`, `finishVoiceSessionAndGenerateReport`, …) and each
 * one is a fresh network round-trip with no shared ceiling. On a flaky connection the learner
 * can tap retry repeatedly, and each tap adds another unbounded `withTimeout(25s)` request.
 *
 * Two consequences:
 *  * **Memory** — each in-flight generation retains its prompt, its JSON schema and the
 *    accumulating response buffer; a dozen concurrent 4 096-token calls is megabytes of
 *    retained heap on a low-RAM device.
 *  * **Quota / cost** — Gemini 429s are treated as *transient* by `isTransientFailure`, so a
 *    storm of parallel calls fails over to the fallback model and multiplies billable traffic.
 *
 * A single shared semaphore converts that unbounded fan-out into back-pressure: queued callers
 * simply suspend (and remain cancellable) instead of piling up sockets.
 */
class ConcurrencyLimiter(
    private val maxConcurrent: Int
) {
    init {
        require(maxConcurrent > 0) { "maxConcurrent must be > 0" }
    }

    private val semaphore = Semaphore(permits = maxConcurrent)

    private val _inFlight = AtomicLong(0)
    /** Live gauge, exposed so tests and telemetry can assert the ceiling is respected. */
    val inFlight: Long get() = _inFlight.get()

    /** Highest concurrency observed since construction. */
    @Volatile
    var peakInFlight: Long = 0
        private set

    suspend fun <T> withPermit(block: suspend () -> T): T {
        semaphore.withPermit {
            val now = _inFlight.incrementAndGet()
            synchronized(this) {
                if (now > peakInFlight) peakInFlight = now
            }
            try {
                return block()
            } finally {
                _inFlight.decrementAndGet()
            }
        }
    }
}

/**
 * Tiny TTL memo cache used to deduplicate identical AI lookups.
 *
 * `lookupDictionary("articulate")` is deterministic, yet the current implementation re-bills
 * Gemini for every visit (the dictionary pane re-fires on each recomposition-triggered search
 * and every tab switch back to Toolkit). Entries are capped so the cache cannot grow without
 * bound, and expired entries are evicted lazily on read.
 */
class TtlMemoCache<K : Any, V : Any>(
    private val ttlMs: Long,
    private val maxEntries: Int = 128,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private data class Entry<V>(val value: V, val expiresAtMs: Long)

    private val store = ConcurrentHashMap<K, Entry<V>>()

    init {
        require(ttlMs > 0) { "ttlMs must be > 0" }
        require(maxEntries > 0) { "maxEntries must be > 0" }
    }

    fun get(key: K): V? {
        val entry = store[key] ?: return null
        if (clock() >= entry.expiresAtMs) {
            store.remove(key, entry)
            return null
        }
        return entry.value
    }

    fun put(key: K, value: V) {
        if (store.size >= maxEntries && !store.containsKey(key)) {
            evictExpired()
            // Still full of live entries: drop one arbitrary entry rather than grow unbounded.
            if (store.size >= maxEntries) {
                store.keys.firstOrNull()?.let { store.remove(it) }
            }
        }
        store[key] = Entry(value, clock() + ttlMs)
    }

    fun evictExpired() {
        val now = clock()
        store.entries.removeIf { now >= it.value.expiresAtMs }
    }

    val size: Int get() = store.size

    fun clear() = store.clear()
}

/**
 * Coalesces concurrent calls for the same key into a single upstream request ("single flight").
 *
 * Without this, two recompositions that both ask for the same dictionary entry produce two
 * billable Gemini calls. With it, the second caller awaits the first caller's result. Failures
 * are *not* cached, so a retry can still succeed.
 */
class SingleFlight<K : Any, V : Any> {

    private val inFlight = ConcurrentHashMap<K, CompletableDeferred<Result<V>>>()

    /**
     * Returns an existing in-flight result for [key], or starts [loader] and shares its outcome
     * with every subsequent caller that arrives while it is still running.
     */
    suspend fun run(key: K, loader: suspend () -> V): Result<V> {
        while (true) {
            val existing = inFlight[key]
            if (existing != null) return existing.await()

            val fresh = CompletableDeferred<Result<V>>()
            val prior = inFlight.putIfAbsent(key, fresh)
            if (prior != null) {
                // Lost the race; wait for the winner instead of issuing a duplicate request.
                return prior.await()
            }

            try {
                val value = loader()
                fresh.complete(Result.success(value))
                return Result.success(value)
            } catch (e: CancellationException) {
                fresh.complete(Result.failure(e))
                throw e
            } catch (e: Exception) {
                fresh.complete(Result.failure(e))
                return Result.failure(e)
            } finally {
                inFlight.remove(key, fresh)
            }
        }
    }

    val size: Int get() = inFlight.size
}
