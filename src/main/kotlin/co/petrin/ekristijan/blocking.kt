package co.petrin.ekristijan

import io.vertx.core.Vertx
import io.vertx.kotlin.coroutines.awaitResult

/**
 * Runs [block] on a worker thread and awaits its result, just like Vert.x's own `awaitBlocking` - except that the task
 * is submitted to the worker pool as *unordered*.
 *
 * `awaitBlocking` delegates to `Context.executeBlocking(handler, resultHandler)`, an overload that implies
 * `ordered = true`. Ordered tasks submitted from one context share a single task queue and run strictly one at a time,
 * in submission order, no matter how many worker threads are idle. Since every route registered via `coroutineHandler`
 * runs on its verticle's single context, that made all blocking work in a verticle serial: a slow query - or a batch of
 * push notifications - stalled every other request to that verticle behind it.
 *
 * Submitting unordered lets independent requests use the worker pool concurrently; the real bound becomes the Hikari
 * connection pool rather than the task queue. Each caller still awaits its own result, so a handler that performs
 * several blocking steps in sequence keeps running them in sequence.
 *
 * Only use this for self-contained units of work. If two blocks must run in a fixed order relative to *each other*
 * across separate requests, this is the wrong tool - put them in one block, or use a transaction.
 */
suspend fun <T> awaitBlockingUnordered(block: () -> T): T = awaitResult { handler ->
    Vertx.currentContext().executeBlocking<T>({ promise ->
        promise.complete(block())
    }, false, { ar ->
        handler.handle(ar)
    })
}
