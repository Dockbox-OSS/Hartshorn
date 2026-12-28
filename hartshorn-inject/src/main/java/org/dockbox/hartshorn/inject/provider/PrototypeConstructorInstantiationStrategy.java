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

import org.dockbox.hartshorn.inject.ComponentKey;
import org.dockbox.hartshorn.inject.ComponentRequestContext;
import org.dockbox.hartshorn.inject.InjectionCapableApplication;
import org.dockbox.hartshorn.inject.annotations.Priority;
import org.dockbox.hartshorn.inject.introspect.ComponentExecutableInvocationAdapter;
import org.dockbox.hartshorn.inject.introspect.InjectorExecutableInvocationAdapter;
import org.dockbox.hartshorn.inject.scope.Scope;
import org.dockbox.hartshorn.util.ApplicationException;
import org.dockbox.hartshorn.util.Tristate;
import org.dockbox.hartshorn.util.describe.ObjectDescriber;
import org.dockbox.hartshorn.util.introspect.view.ConstructorView;
import org.dockbox.hartshorn.util.introspect.view.TypeView;
import org.dockbox.hartshorn.util.option.Option;

/**
 * A {@link PrototypeConstructorInstantiationStrategy} is a {@link InstantiationStrategy} that uses
 * a {@link ConstructorView} to create a new instance of a class. The constructor is looked up based
 * on its parameters, where the constructor with the most parameters is chosen in order to satisfy
 * as many dependencies as possible.
 *
 * <p>If no injectable constructors can be found, the default constructor is used instead. If this
 * constructor is not injectable, an {@link IllegalStateException} is thrown.
 *
 * @param <C> The type of the class to create.
 *
 * @see InstantiationStrategy
 * @see SupplierInstantiationStrategy
 *
 * @since 0.4.4
 *
 * @author Guus Lieben
 */
public final class PrototypeConstructorInstantiationStrategy<C> implements TypeAwareInstantiationStrategy<C> {

    private final ComponentKey<? extends C> componentKey;
    private final LifecycleType lifecycleType;

    private ConstructorView<? extends C> optimalConstructor;
    private boolean lazy = true;
    private int priority = Priority.DEFAULT_PRIORITY;

    private PrototypeConstructorInstantiationStrategy(ComponentKey<? extends C> type, LifecycleType lifecycleType) {
        this.componentKey = type;
        this.lifecycleType = lifecycleType;
    }

    public InstantiationStrategy<C> priority(int priority) {
        this.priority = priority;
        return this;
    }

    /**
     * Creates a new {@link PrototypeConstructorInstantiationStrategy} for the given type, with a
     * prototype lifecycle.
     *
     * @param type the type of the component to create
     * @param <T> the type of the component to create
     *
     * @return a new {@link PrototypeConstructorInstantiationStrategy} for the given type
     */
    public static <T> PrototypeConstructorInstantiationStrategy<T> forPrototype(ComponentKey<? extends T> type) {
        return new PrototypeConstructorInstantiationStrategy<>(type, LifecycleType.PROTOTYPE);
    }

    /**
     * Creates a new {@link PrototypeConstructorInstantiationStrategy} for the given type, with a
     * singleton lifecycle.
     *
     * @param type the type of the component to create
     * @param <T> the type of the component to create
     *
     * @return a new {@link PrototypeConstructorInstantiationStrategy} for the given type
     */
    public static <T> PrototypeConstructorInstantiationStrategy<T> forSingleton(ComponentKey<? extends T> type) {
        return new PrototypeConstructorInstantiationStrategy<>(type, LifecycleType.SINGLETON);
    }

    /**
     * Sets the lazy flag for the provider. If the provider is lazy, the instance will only be
     * created when it is first requested. If the provider is not lazy, the instance will be created
     * immediately after the provider is registered. Note that it remains up to the container to
     * respect this flag, and determine when to create the instance.
     *
     * @param lazy whether the provider should be lazy
     *
     * @return the provider
     */
    public PrototypeConstructorInstantiationStrategy<C> lazy(boolean lazy) {
        this.lazy = lazy;
        return this;
    }

    @Override
    public Option<ObjectContainer<C>> provide(
            InjectionCapableApplication application, ComponentRequestContext requestContext, Scope scope)
            throws ApplicationException {
        Option<? extends ConstructorView<? extends C>> constructor = this.optimalConstructor(application);
        if (constructor.absent()) {
            return Option.empty();
        }
        try {
            ComponentExecutableInvocationAdapter contextAdapter = new InjectorExecutableInvocationAdapter(application)
                    .requestContext(requestContext)
                    // Prefer component scope, but fall back to the given scope (which may be null,
                    // for global)
                    .scope(this.componentKey.scope().orElse(scope));
            return contextAdapter.create(constructor.get()).cast(this.type()).map(instance -> {
                ComponentObjectContainer<C> container =
                        ComponentObjectContainer.ofLifecycleType(instance, this.lifecycleType);
                container.priority(this.priority);
                return container;
            });
        } catch (Throwable throwable) {
            throw new ApplicationException(
                    "Failed to create instance of type " + this.type().getName(), throwable);
        }
    }

    @Override
    public LifecycleType defaultLifecycle() {
        return this.lifecycleType;
    }

    @Override
    public Tristate defaultLazy() {
        return Tristate.valueOf(this.lazy);
    }

    @Override
    public int priority() {
        return this.priority;
    }

    private Option<? extends ConstructorView<? extends C>> optimalConstructor(InjectionCapableApplication application)
            throws ApplicationException {
        TypeView<? extends C> typeView = (TypeView<? extends C>)
                application.environment().introspector().introspect(this.componentKey.parameterizedType());
        if (this.optimalConstructor == null) {
            try {
                this.optimalConstructor = ComponentConstructorResolver.create(application)
                        .findConstructorInImplementation(typeView)
                        .orNull();
            } catch (ApplicationException e) {
                throw e;
            } catch (Throwable throwable) {
                throw new ApplicationException(throwable);
            }
        }
        return Option.of(this.optimalConstructor);
    }

    @Override
    public Class<? extends C> type() {
        return this.componentKey.type();
    }

    @Override
    public String toString() {
        return ObjectDescriber.of(this)
                .field("type", this.componentKey.parameterizedType())
                .field("lifecycleType", this.lifecycleType)
                .field("lazy", this.lazy)
                .describe();
    }
}
