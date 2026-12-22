// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.readModels

import Cratis.Chronicle.Contracts.ReadModels.ReadModelsGrpcKt.ReadModelsCoroutineStub
import Cratis.Chronicle.Contracts.ReadModels.Readmodels
import io.cratis.chronicle.connection.SwappableChannel
import io.grpc.Channel
import io.grpc.Context
import io.grpc.Contexts
import io.grpc.Deadline
import io.grpc.ManagedChannel
import io.grpc.Metadata
import io.grpc.Status
import io.grpc.StatusException
import io.grpc.StatusRuntimeException
import io.grpc.kotlin.GrpcContextElement
import io.grpc.stub.AbstractStub
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.TimeUnit.NANOSECONDS
import kotlin.coroutines.resume
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

private const val MAX_ATTEMPTS = 5
private const val INITIAL_BACKOFF_MILLIS = 1_000L
private const val WAIT_BUDGET_MILLIS = 10_000L
private val retryAfterKey: Metadata.Key<String> = Metadata.Key.of("retry-after", Metadata.ASCII_STRING_MARSHALLER)

/** A keyed read with a session can open session-scoped server state. */
internal suspend fun ReadModelsCoroutineStub.getInstanceByKeyWithRetry(
    request: Readmodels.GetInstanceByKeyRequest
): Readmodels.GetInstanceByKeyResponse =
    if (request.sessionId.isEmpty()) retryUnavailableRead(this) { getInstanceByKey(request) }
    else getInstanceByKey(request)

/** Opt in only at a side-effect-free unary read RPC, not around its caller or on the channel. */
internal suspend fun <T> retryUnavailableRead(stub: AbstractStub<*>, read: suspend () -> T): T {
    val context = Context.current()
    return withContext(GrpcContextElement(context)) { retryRead(stub, context, read) }
}

private suspend fun <T> retryRead(stub: AbstractStub<*>, context: Context, read: suspend () -> T): T {
    var backoff = INITIAL_BACKOFF_MILLIS
    var waitBudget = WAIT_BUDGET_MILLIS
    var attempt = 1
    while (true) {
        currentCoroutineContext().ensureActive()
        try {
            return read()
        } catch (failure: Exception) {
            if (attempt++ == MAX_ATTEMPTS) throw failure
            val wait = retryWait(failure.unavailableRetryAfter(), backoff, waitBudget) ?: throw failure
            context.awaitRetry(wait, stub, failure)
            waitBudget -= wait
            backoff = minOf(backoff * 3 / 2, WAIT_BUDGET_MILLIS)
        }
    }
}

private fun Channel.throwIfShutDown(failure: Exception) {
    val managed = if (this is SwappableChannel) current else this as? ManagedChannel
    if (managed?.isShutdown == true) throw failure
}

private fun retryWait(retryAfter: Duration?, backoff: Long, budget: Long): Long? {
    val base = retryAfter?.inWholeMilliseconds ?: backoff
    if (base > budget) return null
    val jitter = base / 5
    val wait = base + Random.nextLong(if (retryAfter == null) -jitter else 0, jitter + 1)
    return minOf(wait, budget)
}

private fun Exception.unavailableRetryAfter(): Duration? {
    val (status, trailers) = when (this) {
        is StatusException -> status to trailers
        is StatusRuntimeException -> status to trailers
        else -> throw this
    }
    if (status.code != Status.Code.UNAVAILABLE) throw this
    return trailers?.get(retryAfterKey)?.let(::parseRetryAfter)
}

private fun parseRetryAfter(value: String): Duration? {
    if (value.isEmpty() || value.any { it !in '0'..'9' }) return null
    return value.toLongOrNull()?.seconds ?: Duration.INFINITE
}

private fun Deadline?.remaining(): Duration = this?.timeRemaining(NANOSECONDS)?.nanoseconds ?: Duration.INFINITE

private suspend fun Context.awaitRetry(wait: Long, stub: AbstractStub<*>, failure: Exception) {
    val channel = stub.channel
    val stubDeadline = stub.callOptions.deadline
    // The same stub and gRPC context carry their absolute deadlines to every attempt.
    fun remainingTime(): Duration = minOf(stubDeadline.remaining(), deadline.remaining())
    channel.throwIfShutDown(failure)
    if (wait.milliseconds >= remainingTime()) throw failure

    waitForRetry(wait)
    if (remainingTime() <= Duration.ZERO) throw failure
    Contexts.statusFromCancelled(this)?.let { throw it.asException() }
    channel.throwIfShutDown(failure)
}

private suspend fun Context.waitForRetry(wait: Long) {
    if (this === Context.ROOT) {
        delay(wait)
        return
    }

    // Unlike an in-flight RPC, backoff has no transport to listen for gRPC context cancellation.
    withTimeoutOrNull(wait) {
        var listener: Context.CancellationListener? = null
        try {
            suspendCancellableCoroutine { continuation ->
                val onCancel = Context.CancellationListener { continuation.resume(Unit) }
                listener = onCancel
                addListener(onCancel) { it.run() }
            }
        } finally {
            listener?.let(::removeListener)
        }
    }
}
