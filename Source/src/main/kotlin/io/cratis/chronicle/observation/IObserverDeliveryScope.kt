// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.observation

import kotlin.coroutines.CoroutineContext

/**
 * Contributes to the coroutine context every observer delivery runs in: each reactor handler invocation (per event or per
 * batch, with its middlewares and returned side effects) and each reducer fold of an event source.
 *
 * A host uses it to give the work the ambient state of the events it handles, such as the rehearsal their namespace
 * belongs to, without every reactor having to do it. Register scopes with [io.cratis.chronicle.ChronicleOptions.withObserverDeliveryScopes];
 * with the Spring Boot starter, every bean implementing it is registered, in `@Order`. The contexts of all scopes are
 * combined in registration order, so a later scope wins for the same key.
 *
 * Java implements it by returning a context element, or `EmptyCoroutineContext.INSTANCE` to contribute nothing.
 */
fun interface IObserverDeliveryScope {
    /**
     * The coroutine context the delivery described by [context] runs in. Called once per delivery; it must not block,
     * and a scope that throws fails the delivery like a failing handler.
     */
    fun enter(context: ObserverDeliveryContext): CoroutineContext
}
