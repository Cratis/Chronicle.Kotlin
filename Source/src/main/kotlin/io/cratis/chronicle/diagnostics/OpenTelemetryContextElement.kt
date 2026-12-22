// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.diagnostics

import io.opentelemetry.context.Context
import io.opentelemetry.context.Scope
import kotlinx.coroutines.ThreadContextElement
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

/**
 * Makes an OpenTelemetry [Context] current on whichever thread the coroutine runs on, for as long as
 * it runs there. A span made current with a plain thread-local scope would stay on the thread a
 * coroutine suspended on, and be what an unrelated coroutine found next.
 */
internal class OpenTelemetryContextElement(private val context: Context) :
    AbstractCoroutineContextElement(Key), ThreadContextElement<Scope> {

    override fun updateThreadContext(context: CoroutineContext): Scope = this.context.makeCurrent()

    override fun restoreThreadContext(context: CoroutineContext, oldState: Scope) = oldState.close()

    companion object Key : CoroutineContext.Key<OpenTelemetryContextElement>
}
