package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

/**
 * Tests for the three concurrency primitives that back the Gemini layer.
 */
class AiConcurrencyTest {

    // ------------------------------------------------------------ ConcurrencyLimiter

    @Test
    fun `limiter never allows more than the configured permits`() = runBlocking {
        val limiter = ConcurrencyLimiter(maxConcurrent = 3)
        val current = AtomicInteger(0)
        val observedMax = AtomicInteger(0)
        val guard = Mutex()

        val jobs = (1..40).map {
            async(Dispatchers.Default) {
                limiter.withPermit {
                    val now = current.incrementAndGet()
                    guard.withLock { if (now > observedMax.get()) observedMax.set(now) }
                    delay(5)
                    current.decrementAndGet()
                }
            }
        }
        jobs.awaitAll()

        assertTrue(
            "observed ${observedMax.get()} concurrent generations, limit was 3",
            observedMax.get() <= 3
        )
        assertEquals("all permits must be returned", 0, limiter.inFlight)
    }

    @Test
    fun `limiter actually reaches its ceiling under load`() = runBlocking {
        // Guards against a "limiter" that silently serialises everything to 1.
        val limiter = ConcurrencyLimiter(maxConcurrent = 4)
        val barrier = AtomicInteger(0)
        val maxSeen = AtomicInteger(0)
        val guard = Mutex()

        (1..12).map {
            launch(Dispatchers.Default) {
                limiter.withPermit {
                    val now = barrier.incrementAndGet()
                    guard.withLock { if (now > maxSeen.get()) maxSeen.set(now) }
                    delay(30)
                    barrier.decrementAndGet()
                }
            }
        }.forEach { it.join() }

        assertTrue("expected >= 2 concurrent workers, saw ${maxSeen.get()}", maxSeen.get() >= 2)
        assertEquals(4L, limiter.peakInFlight)
    }

    @Test
    fun `permits are released when the block throws`() = runBlocking {
        val limiter = ConcurrencyLimiter(maxConcurrent = 1)

        runCatching {
            limiter.withPermit<Unit> { throw IllegalStateException("boom") }
        }

        assertEquals("a failed call must not leak its permit", 0, limiter.inFlight)

        // The single permit must be usable again immediately.
        val value = limiter.withPermit { 42 }
        assertEquals(42, value)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `limiter rejects a non-positive ceiling`() {
        ConcurrencyLimiter(maxConcurrent = 0)
    }

    // ------------------------------------------------------------ TtlMemoCache

    @Test
    fun `cache returns a value before expiry and null after`() {
        var now = 1_000L
        val cache = TtlMemoCache<String, String>(ttlMs = 500, clock = { now })

        cache.put("articulate", "fluent")

        now = 1_499L
        assertEquals("fluent", cache.get("articulate"))

        now = 1_500L // boundary: expiry is inclusive
        assertNull("entry must be gone at the TTL boundary", cache.get("articulate"))
    }

    @Test
    fun `expired entries are evicted on read so memory does not creep`() {
        var now = 0L
        val cache = TtlMemoCache<String, String>(ttlMs = 10, clock = { now })

        cache.put("a", "1")
        cache.put("b", "2")
        assertEquals(2, cache.size)

        now = 100L
        cache.get("a")
        assertEquals("reading an expired key should drop it", 1, cache.size)
    }

    @Test
    fun `cache never exceeds its maximum entry count`() {
        val cache = TtlMemoCache<Int, String>(ttlMs = 60_000, maxEntries = 10, clock = { 0L })

        (1..100).forEach { cache.put(it, "v$it") }

        assertTrue("cache grew to ${cache.size}", cache.size <= 10)
    }

    @Test
    fun `overwriting an existing key does not evict a neighbour`() {
        val cache = TtlMemoCache<Int, String>(ttlMs = 60_000, maxEntries = 2, clock = { 0L })
        cache.put(1, "one")
        cache.put(2, "two")

        cache.put(1, "ONE")

        assertEquals("ONE", cache.get(1))
        assertEquals("two", cache.get(2))
    }

    // ------------------------------------------------------------ SingleFlight

    @Test
    fun `concurrent identical calls share one upstream request`() = runBlocking {
        val flight = SingleFlight<String, Int>()
        val upstreamCalls = AtomicInteger(0)

        val results = (1..10).map {
            async(Dispatchers.Default) {
                flight.run("articulate") {
                    upstreamCalls.incrementAndGet()
                    delay(40) // long enough that all ten callers overlap
                    99
                }
            }
        }.awaitAll()

        assertEquals("expected exactly one upstream call", 1, upstreamCalls.get())
        assertTrue(results.all { it.getOrNull() == 99 })
    }

    @Test
    fun `different keys are not coalesced`() = runBlocking {
        val flight = SingleFlight<String, String>()
        val calls = AtomicInteger(0)

        val a = async { flight.run("a") { calls.incrementAndGet(); delay(20); "A" } }
        val b = async { flight.run("b") { calls.incrementAndGet(); delay(20); "B" } }

        assertEquals("A", a.await().getOrNull())
        assertEquals("B", b.await().getOrNull())
        assertEquals(2, calls.get())
    }

    @Test
    fun `a failed flight is not cached so a retry can succeed`() = runBlocking {
        val flight = SingleFlight<String, String>()
        val attempts = AtomicInteger(0)

        val first = flight.run("word") {
            attempts.incrementAndGet()
            throw IllegalStateException("network down")
        }
        assertTrue(first.isFailure)

        val second = flight.run("word") {
            attempts.incrementAndGet()
            "recovered"
        }

        assertEquals("recovered", second.getOrNull())
        assertEquals("the retry must hit the loader again", 2, attempts.get())
        assertEquals("in-flight map must be drained", 0, flight.size)
    }

    @Test
    fun `waiters observe the same success instance`() = runBlocking {
        val flight = SingleFlight<String, MutableList<Int>>()

        val one = async { flight.run("k") { delay(30); mutableListOf(1) } }
        val two = async { flight.run("k") { delay(30); mutableListOf(2) } }

        val a = one.await().getOrNull()
        val b = two.await().getOrNull()

        assertNotNull(a)
        assertEquals("both callers must get the single upstream value", a, b)
    }
}
