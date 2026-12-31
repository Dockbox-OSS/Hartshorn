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

package org.dockbox.hartshorn.test.mocking;

import java.util.HashSet;
import java.util.Set;
import org.dockbox.hartshorn.context.DefaultContext;
import org.dockbox.hartshorn.inject.ComponentKey;
import org.dockbox.hartshorn.inject.ContextKey;
import org.dockbox.hartshorn.inject.provider.LifecycleType;
import org.dockbox.hartshorn.spi.DiscoveryService;
import org.dockbox.hartshorn.spi.ServiceDiscoveryException;
import org.dockbox.hartshorn.util.introspect.view.FieldView;
import org.dockbox.hartshorn.util.option.Option;
import org.jspecify.annotations.Nullable;

/**
 * Context for managing mock components within the application.
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
public class MockComponentContext extends DefaultContext {

    public static final ContextKey<MockComponentContext> CONTEXT_KEY = ContextKey.builder(MockComponentContext.class)
            .fallback(MockComponentContext::new)
            .build();

    /**
     * Definition of a mock component within the context.
     *
     * @param componentKey the key of the component being mocked
     * @param priority the priority of the mock
     * @param definition the field definition of the mock
     * @param mockType the type of mock (MOCK or SPY)
     * @param lifecycle the lifecycle of the mock component
     * @param <T> the type of the component being mocked
     *
     * @since 0.8.0
     *
     * @author Guus Lieben
     */
    public record ComponentDefinition<T>(
            ComponentKey<T> componentKey,
            int priority,
            FieldView<?, ?> definition,
            MockType mockType,
            LifecycleType lifecycle) {}

    /**
     * Types of mock components.
     *
     * @since 0.8.0
     *
     * @author Guus Lieben
     */
    public enum MockType {
        /**
         * Mock component, mocking the behavior of the original component without invoking its real implementation.
         */
        MOCK,
        /**
         * Spy component, partially mocking the behavior of the original component while still invoking its real
         * implementation.
         */
        SPY,
    }

    private final Set<ComponentDefinition<?>> mocks = new HashSet<>();
    private @Nullable MockProvider provider;

    /**
     * Retrieves the current mock provider, discovering it if necessary.
     *
     * @return the active mock provider
     */
    public synchronized MockProvider provider() {
        if (this.provider == null) {
            try {
                this.provider = DiscoveryService.instance().discover(MockProvider.class);
            } catch (ServiceDiscoveryException e) {
                throw new IllegalStateException(
                        "Expected exactly one MockProvider on the test classpath (for example, "
                                + "hartshorn-testsuite-mockito). " + e.getMessage(),
                        e);
            }
        }
        return this.provider;
    }

    /**
     * Clears the caches of the current provider, if any was active.
     */
    public synchronized void clearCaches() {
        if (this.provider != null) {
            this.provider.clearCaches();
        }
    }

    /**
     * Adds a mock component definition to the context.
     *
     * @param mock the mock component definition to add
     */
    public void addMock(ComponentDefinition<?> mock) {
        this.mocks.add(mock);
    }

    /**
     * Retrieves all mock component definitions in the context.
     *
     * @return an unmodifiable set of mock component definitions
     */
    public Set<ComponentDefinition<?>> mocks() {
        return Set.copyOf(this.mocks);
    }

    /**
     * Checks if a mock component with the specified key, priority, and mock type exists in the context.
     *
     * @param componentKey the key of the component being mocked
     * @param priority the priority of the mock
     * @param mockType the type of mock (MOCK or SPY)
     * @param <T> the type of the component being mocked
     *
     * @return true if a matching mock exists, false otherwise
     */
    public <T> boolean containsMock(ComponentKey<T> componentKey, int priority, MockType mockType) {
        return this.mocks.stream()
                .anyMatch(mock -> mock.priority() == priority
                        && mock.componentKey().equals(componentKey)
                        && mock.mockType() == mockType);
    }

    /**
     * Retrieves a mock component definition with the specified key and priority from the context.
     *
     * @param componentKey the key of the component being mocked
     * @param priority the priority of the mock
     * @param <T> the type of the component being mocked
     *
     * @return an {@link Option} containing the matching mock component definition, or empty if none found
     */
    public <T> Option<ComponentDefinition<T>> getMock(ComponentKey<T> componentKey, int priority) {
        return this.mocks.stream()
                .filter(mock ->
                        mock.priority() == priority && mock.componentKey().equals(componentKey))
                .map(mock -> (ComponentDefinition<T>) mock)
                .collect(Option.collector());
    }
}
