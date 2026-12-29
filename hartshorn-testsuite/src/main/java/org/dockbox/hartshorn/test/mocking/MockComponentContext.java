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
import org.dockbox.hartshorn.util.introspect.view.FieldView;
import org.dockbox.hartshorn.util.option.Option;

public class MockComponentContext extends DefaultContext {

    public static final ContextKey<MockComponentContext> CONTEXT_KEY = ContextKey.builder(MockComponentContext.class)
            .fallback(MockComponentContext::new)
            .build();

    public record ComponentDefinition<T>(
            ComponentKey<T> componentKey,
            int priority,
            FieldView<?, ?> definition,
            MockType mockType,
            LifecycleType lifecycle) {}

    public enum MockType {
        MOCK,
        SPY,
    }

    private final Set<ComponentDefinition<?>> mocks = new HashSet<>();

    public void addMock(ComponentDefinition<?> mock) {
        this.mocks.add(mock);
    }

    public Set<ComponentDefinition<?>> mocks() {
        return Set.copyOf(this.mocks);
    }

    public <T> boolean containsMock(ComponentKey<T> componentKey, int priority, MockType mockType) {
        return this.mocks.stream()
                .anyMatch(mock -> mock.priority() == priority
                        && mock.componentKey().equals(componentKey)
                        && mock.mockType() == mockType);
    }

    public <T> Option<ComponentDefinition<T>> getMock(ComponentKey<T> componentKey, int priority) {
        return this.mocks.stream()
                .filter(mock ->
                        mock.priority() == priority && mock.componentKey().equals(componentKey))
                .map(mock -> (ComponentDefinition<T>) mock)
                .collect(Option.collector());
    }
}
