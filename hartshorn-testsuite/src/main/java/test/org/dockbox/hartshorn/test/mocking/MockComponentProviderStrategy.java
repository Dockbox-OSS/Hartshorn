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
import org.dockbox.hartshorn.inject.ComponentRequestContext;
import org.dockbox.hartshorn.inject.ComponentResolutionException;
import org.dockbox.hartshorn.inject.annotations.Priority;
import org.dockbox.hartshorn.inject.provider.ComponentObjectContainer;
import org.dockbox.hartshorn.inject.provider.ObjectContainer;
import org.dockbox.hartshorn.inject.provider.strategy.ComponentProviderStrategy;
import org.dockbox.hartshorn.inject.provider.strategy.ComponentProviderStrategyChain;
import org.dockbox.hartshorn.util.ApplicationException;

public class MockComponentProviderStrategy implements ComponentProviderStrategy {

    @Override
    public <T> ObjectContainer<T> get(
            ComponentKey<T> componentKey,
            ComponentRequestContext requestContext,
            ComponentProviderStrategyChain<T> chain)
            throws ComponentResolutionException, ApplicationException {
        MockComponentContext context = chain.application()
                .firstContext(MockComponentContext.CONTEXT_KEY)
                .get();

        int priority = Priority.DEFAULT_PRIORITY;
        if (requestContext.isForInjectionPoint()) {
            priority = chain.application()
                    .environment()
                    .priorityResolver()
                    .resolve(requestContext.injectionPoint().annotatedElement());
        }

        if (context.containsMock(componentKey, priority, MockComponentContext.MockType.MOCK)) {
            MockComponentContext.ComponentDefinition<T> definition =
                    context.getMock(componentKey, priority).get();
            // Lifecycle of the mock should match the definition, similar to a simplified binding
            // definition. Lifecycle is provided as hint, post-processing is expected to handle
            // actual caching and lifecycle management where needed.
            return ComponentObjectContainer.ofLifecycleType(
                    context.provider().mock(componentKey.type()), definition.lifecycle());
        }
        return chain.get(componentKey, requestContext);
    }
}
