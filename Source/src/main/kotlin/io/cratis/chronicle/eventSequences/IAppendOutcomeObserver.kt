// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.eventSequences

/**
 * Sees the outcome of every append before the caller gets it.
 *
 * Unlike [IEventSequence.appendOperations], which is an asynchronous flow that may drop entries under pressure, an
 * observer is invoked inline, in the appender's coroutine, once per completed append and before the append returns. It
 * can therefore act as a completion barrier, for example to account for a rejected append whose result the caller
 * ignores, and it sees the appender's coroutine context.
 *
 * Observers see successful and rejected results on every append path: single and batch appends, appends with
 * schedules, compensations, and calls through the blocking Java facade. A batch is delivered once, with all of its
 * results. An append that fails before the kernel answers, such as a transport failure, has no outcome and is not
 * delivered.
 *
 * Register observers with [io.cratis.chronicle.ChronicleOptions.withAppendOutcomeObservers]; with the Spring Boot
 * starter, every bean implementing it is registered, in `@Order`, on the options the starter provides. Observers share
 * one read-only snapshot of the results. An observer that throws, including when its own timeout expires, is logged and
 * skipped: it does not change the result returned to the caller, cause a retry, or stop later observers. Only
 * cancellation of the appender propagates. Keep observers short, since the append waits for them.
 */
fun interface IAppendOutcomeObserver {
    /**
     * Called with the outcome of an append to [sequence], before the append returns.
     *
     * @param sequence The event sequence that was appended to.
     * @param results Every event of the append with its result, in the order they were appended.
     */
    suspend fun onAppended(sequence: EventSequenceId, results: List<AppendedEventWithResult>)
}
