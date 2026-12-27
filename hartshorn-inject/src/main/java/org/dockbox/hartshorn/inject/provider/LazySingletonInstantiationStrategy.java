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

package org.dockbox.hartshorn.inject.provider;

import org.dockbox.hartshorn.inject.ComponentRequestContext;
import org.dockbox.hartshorn.inject.InjectionCapableApplication;
import org.dockbox.hartshorn.inject.scope.Scope;
import org.dockbox.hartshorn.util.ApplicationException;
import org.dockbox.hartshorn.util.IllegalModificationException;
import org.dockbox.hartshorn.util.Tristate;
import org.dockbox.hartshorn.util.describe.ObjectDescriber;
import org.dockbox.hartshorn.util.function.CheckedFunction;
import org.dockbox.hartshorn.util.option.Option;

/**
 * A provider that always returns the same instance, but does not initialize it until it is
 * requested. While the instance is available, this provider is not type-aware, as the instance
 * may be {@code null}, deviate from the binding key, or should not be initialized until it is
 * actually requested.
 *
 * @param <T> the type of the instance
 *
 * @since 0.4.12
 *
 * @author Guus Lieben
 */
public class LazySingletonInstantiationStrategy<T> implements NonTypeAwareInstantiationStrategy<T> {

    private final CheckedFunction<Scope, T> supplier;
    private final int priority;
    private T instance;

    public LazySingletonInstantiationStrategy(CheckedFunction<Scope, T> supplier, int priority) {
        this.supplier = supplier;
        this.priority = priority;
    }

    @Override
    public Option<ObjectContainer<T>> provide(
            InjectionCapableApplication application, ComponentRequestContext requestContext, Scope scope)
            throws ApplicationException {
        // TODO: Determine if we can avoid caching here, and capture all caching in
        //  owning containers. Thus, we would only call this supplier once per component.
        //  The main problem currently lies in component collections, which rely on the provider
        //  instead of the container to provide instances.
        //  Current implementation works, but is not ideal as it bypasses the central singleton
        //  cache per scope.
        if (this.instance == null) {
            this.instance = this.supplier.apply(scope);
            if (this.instance == null) {
                throw new IllegalModificationException("Cannot bind null instance");
            }
        }
        ComponentObjectContainer<T> container = ComponentObjectContainer.ofSingleton(this.instance);
        container.priority(this.priority);
        return Option.of(container);
    }

    @Override
    public LifecycleType defaultLifecycle() {
        return LifecycleType.SINGLETON;
    }

    @Override
    public Tristate defaultLazy() {
        return Tristate.TRUE;
    }

    @Override
    public int priority() {
        return this.priority;
    }

    @Override
    public String toString() {
        return ObjectDescriber.of(this).field("supplier", this.supplier).describe();
    }
}
