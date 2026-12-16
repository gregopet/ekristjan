package co.petrin.ekristijan

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.FreeSpec
import io.kotest.matchers.shouldBe
import io.vertx.kotlin.coroutines.CoroutineVerticle
import io.vertx.kotlin.coroutines.await
import io.vertx.kotlin.coroutines.awaitBlocking
import io.vertx.core.Vertx
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import java.util.concurrent.BrokenBarrierException
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.TimeUnit.MILLISECONDS
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * Proves that [awaitBlockingUnordered] lets blocking tasks submitted from a single context overlap, while Vert.x's own
 * (ordered) `awaitBlocking` serializes them.
 *
 * The trick is a rendezvous: each blocking block parks on a shared barrier until the *other* one arrives. The barrier
 * can only trip if both blocks hold a worker thread at the same moment, so a successful rendezvous is direct evidence
 * that the second submission was not queued behind the first.
 */
class BlockingSpec : FreeSpec({

    val vertx = Vertx.vertx()

    /** A verticle whose only job is to lend tests its context - the same setup `coroutineHandler` routes run under. */
    class ContextVerticle : CoroutineVerticle() {
        suspend fun <T> onContext(block: suspend CoroutineScope.() -> T): T = async { block() }.await()
    }

    val verticle = ContextVerticle()
    beforeSpec { vertx.deployVerticle(verticle).await() }
    afterSpec { vertx.close().await() }

    /**
     * A pair of blocking blocks that each wait for the other for at most [timeoutMillis], returning whether the two of
     * them met. A timeout breaks the barrier, so the straggler fails fast rather than waiting out the full timeout.
     */
    fun rendezvousPair(timeoutMillis: Long): List<() -> Boolean> {
        val barrier = CyclicBarrier(2)
        val attempt = {
            try {
                barrier.await(timeoutMillis, MILLISECONDS)
                true
            } catch (e: TimeoutException) {
                false
            } catch (e: BrokenBarrierException) {
                false
            }
        }
        return listOf(attempt, attempt)
    }

    "Two blocking tasks submitted from the same context" - {

        "run concurrently when submitted unordered" {
            val (first, second) = rendezvousPair(timeoutMillis = 10_000)
            val met = verticle.onContext {
                listOf(
                    async { awaitBlockingUnordered(first) },
                    async { awaitBlockingUnordered(second) },
                ).awaitAll()
            }
            withClue("both blocks should have been on a worker thread at the same time") {
                met shouldBe listOf(true, true)
            }
        }

        "run one after another with Vert.x's ordered awaitBlocking - the behaviour we are avoiding" {
            val (first, second) = rendezvousPair(timeoutMillis = 1_000)
            val met = verticle.onContext {
                listOf(
                    async { awaitBlocking(first) },
                    async { awaitBlocking(second) },
                ).awaitAll()
            }
            withClue("the ordered task queue should have kept the second block from ever starting in time") {
                met shouldBe listOf(false, false)
            }
        }
    }

    "Blocking tasks awaited in sequence by one coroutine still run in order" {
        val running = AtomicInteger(0)
        val maxConcurrent = AtomicInteger(0)
        val order = AtomicReference(emptyList<Int>())

        verticle.onContext {
            (1..5).forEach { i ->
                awaitBlockingUnordered {
                    maxConcurrent.accumulateAndGet(running.incrementAndGet(), ::maxOf)
                    order.updateAndGet { it + i }
                    Thread.sleep(20)
                    running.decrementAndGet()
                }
            }
        }

        order.get() shouldBe listOf(1, 2, 3, 4, 5)
        maxConcurrent.get() shouldBe 1
    }
})
