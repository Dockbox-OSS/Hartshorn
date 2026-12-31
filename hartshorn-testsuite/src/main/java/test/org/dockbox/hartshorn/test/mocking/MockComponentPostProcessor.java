/*
 * Copyright 2019-2026 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package test.org.dockbox.hartshorn.test.mocking;

import org.dockbox.hartshorn.inject.ComponentKey;
import org.dockbox.hartshorn.inject.InjectionCapableApplication;
import org.dockbox.hartshorn.inject.annotations.Priority;
import org.dockbox.hartshorn.inject.processing.ComponentPostProcessor;
import org.dockbox.hartshorn.inject.processing.ComponentProcessingContext;
import org.dockbox.hartshorn.inject.provider.ObjectContainer;
import org.jspecify.annotations.Nullable;

public class MockComponentPostProcessor extends ComponentPostProcessor {

    @Override
    public <T> boolean isCompatible(ComponentProcessingContext<T> processingContext) {
        ComponentKey<T> componentKey = processingContext.key();
        MockComponentContext context = processingContext
                .application()
                .firstContext(MockComponentContext.CONTEXT_KEY)
                .get();

        ObjectContainer<T> container = processingContext.container();
        int priority = container != null ? container.priority() : Priority.DEFAULT_PRIORITY;

        return context.getMock(componentKey, priority)
                .peek(mock -> processingContext.put(MockComponentContext.ComponentDefinition.class, mock))
                .present();
    }

    @Override
    public <T> T initializeComponent(
            InjectionCapableApplication application,
            @Nullable T instance,
            ComponentProcessingContext<T> processingContext) {
        var definition = processingContext.get(MockComponentContext.ComponentDefinition.class);
        MockProvider provider =
                application.firstContext(MockComponentContext.CONTEXT_KEY).get().provider();
        return switch (definition.mockType()) {
            case MOCK -> {
                // Only for verification, actual instantiation is expected to be performed in
                // MockComponentProviderStrategy.
                if (instance == null || !provider.isMock(instance)) {
                    throw new IllegalStateException(
                            "Expected a mock instance for component " + processingContext.key());
                }
                yield instance;
            }
            case SPY -> provider.spy(processingContext.instance());
            case null -> instance;
        };
    }
}
