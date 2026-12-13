// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.observation

import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.withContext

/**
 * Runs the deliveries of one observer inside the coroutine context its [IObserverDeliveryScope]s contribute.
 *
 * @param scopes The registered scopes, combined in order.
 * @param context The delivery the scopes are told about.
 */
internal class ObserverDelivery(
    private val scopes: List<IObserverDeliveryScope>,
    private val context: ObserverDeliveryContext?
) {
    /** Runs [work] in the contributed context, or directly when no scope is registered. */
    suspend fun <T> run(work: suspend () -> T): T {
        if (scopes.isEmpty() || context == null) return work()
        val combined = scopes.fold(EmptyCoroutineContext as CoroutineContext) { contributed, scope -> contributed + scope.enter(context) }
        return if (combined == EmptyCoroutineContext) work() else withContext(combined) { work() }
    }

    companion object {
        /** Runs every delivery directly. */
        val none: ObserverDelivery = ObserverDelivery(emptyList(), null)
    }
}
