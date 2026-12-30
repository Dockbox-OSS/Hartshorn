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

package org.dockbox.hartshorn.inject.binding;

import java.util.Set;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import org.dockbox.hartshorn.inject.ComponentKey;
import org.dockbox.hartshorn.inject.provider.InstantiationStrategy;

/**
 * A {@link SubscribableBindingHierarchy} is a {@link BindingHierarchy} that can be subscribed to.
 * If the delegate {@link BindingHierarchy} is updated, the given subscriber will be notified. This
 * allows for external components to react to changes in the hierarchy, without having to poll the
 * hierarchy for changes.
 *
 * @param <C> The type of the wrapped {@link BindingHierarchy}.
 *
 * @since 0.4.3
 *
 * @author Guus Lieben
 */
public class SubscribableBindingHierarchy<C>
        implements PrunableBindingHierarchy<C>, AliasableBindingHierarchy<C>, BindingHierarchyWrapper<C> {

    private final Consumer<BindingHierarchy<C>> onUpdate;

    private AliasableBindingHierarchy<C> real;

    public SubscribableBindingHierarchy(BindingHierarchy<C> real, Consumer<BindingHierarchy<C>> onUpdate) {
        this.real = real instanceof AliasableBindingHierarchy<C> aliasable
                ? aliasable
                : new AliasableBindingHierarchyAdapter<>(real);
        this.onUpdate = onUpdate;
    }

    /**
     * @return The wrapped {@link BindingHierarchy}.
     */
    protected AliasableBindingHierarchy<C> real() {
        return this.real;
    }

    @Override
    public void alias(ComponentKey<? super C> componentKey) {
        this.real().alias(componentKey);
    }

    @Override
    public Set<ComponentKey<? super C>> aliases() {
        return this.real().aliases();
    }

    @Override
    public AliasableBindingHierarchy<C> add(InstantiationStrategy<C> strategy) {
        this.real = this.real().add(strategy);
        return this.hierarchyUpdated();
    }

    @Override
    public AliasableBindingHierarchy<C> merge(BindingHierarchy<C> hierarchy) {
        return this.real().merge(hierarchy);
    }

    @Override
    public <T> boolean isCompatible(ComponentKey<T> key) {
        return this.real().isCompatible(key);
    }

    /**
     * Notifies the subscriber of a change in the hierarchy.
     *
     * @return Itself, for chaining.
     */
    private AliasableBindingHierarchy<C> hierarchyUpdated() {
        this.onUpdate.accept(this.real());
        return this;
    }

    @Override
    public String toString() {
        return this.real().toString();
    }

    @Override
    public boolean prune(int priority) {
        return this.pruneMatching(hierarchy -> hierarchy.prune(priority) ? 1 : 0) > 0;
    }

    @Override
    public int pruneAbove(int priority) {
        return this.pruneMatching(hierarchy -> hierarchy.pruneAbove(priority));
    }

    @Override
    public int pruneBelow(int priority) {
        return this.pruneMatching(hierarchy -> hierarchy.pruneBelow(priority));
    }

    private int pruneMatching(ToIntFunction<PrunableBindingHierarchy<C>> operation) {
        BindingHierarchy<C> hierarchy = this.real();
        while (!(hierarchy instanceof PrunableBindingHierarchy<C> prunable)) {
            if (!(hierarchy instanceof BindingHierarchyWrapper<C> wrapper)) {
                return 0;
            }
            hierarchy = wrapper.delegate();
        }
        int removed = operation.applyAsInt(prunable);
        if (removed > 0) {
            this.hierarchyUpdated();
        }
        return removed;
    }

    @Override
    public BindingHierarchy<C> delegate() {
        return this.real();
    }
}
