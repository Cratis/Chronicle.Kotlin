// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.artifacts

import io.grpc.Status
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlin.time.Duration.Companion.seconds

/** Runs a registration pass on the current connection until it succeeds or fails permanently. */
internal suspend fun retryAutomaticRegistration(register: suspend () -> Unit): Boolean {
    var wait = 1.seconds
    while (true) {
        currentCoroutineContext().ensureActive()
        try {
            register()
            currentCoroutineContext().ensureActive()
            return true
        } catch (failure: Exception) {
            // Only a cancellation of this coroutine stops the retry quietly. One from inside the pass, such as
            // a timeout in an observer, is a failure like any other and has to be reported.
            currentCoroutineContext().ensureActive()
            failure.reportRegistrationFailure()
            if (!failure.isTemporaryRegistrationFailure()) return false
        }
        delay(wait)
        wait = (wait * 2).coerceAtMost(30.seconds)
    }
}

private fun Exception.isTemporaryRegistrationFailure(): Boolean = when (this) {
    is ArtifactRegistrationFailed -> failures.isNotEmpty() && failures.all { it.cause.hasTemporaryStatus() }
    else -> hasTemporaryStatus()
}

private fun Throwable.hasTemporaryStatus(): Boolean = when (Status.fromThrowable(this).code) {
    Status.Code.UNAVAILABLE, Status.Code.DEADLINE_EXCEEDED -> true
    else -> false
}

private fun Exception.reportRegistrationFailure() {
    if (this is ArtifactRegistrationFailed) {
        failures.forEach { failure ->
            System.err.println("[EventStore] Automatic registration of '${failure.name}' failed: ${failure.cause.message}")
        }
    } else {
        System.err.println("[EventStore] Automatic registration of artifacts failed: $message")
    }
}
