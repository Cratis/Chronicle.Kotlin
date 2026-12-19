// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.observation;

import io.cratis.chronicle.events.EventContext;
import io.cratis.chronicle.events.EventTypeGeneration;

/** Java call sites for the generation delivery annotation and observation context. */
public final class JavaPinnedObservers {
    @Reactor
    @GenerationDelivery(EventGenerationDelivery.Pinned)
    public static class PinnedReactor {
        public void bookAdded(JavaBookAdded event) {
        }
    }

    @Reducer
    @GenerationDelivery(EventGenerationDelivery.Pinned)
    public static class PinnedReducer {
        public JavaBookState bookAdded(JavaBookAdded event, JavaBookState state) {
            return new JavaBookState(event.title(), true);
        }
    }

    public static Integer appendedGeneration(EventContext context) {
        EventTypeGeneration generation = context.getAppendedGeneration();
        return generation == null ? null : generation.getValue();
    }
}
