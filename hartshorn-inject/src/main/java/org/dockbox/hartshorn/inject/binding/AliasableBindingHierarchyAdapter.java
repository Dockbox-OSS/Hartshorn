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

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;
import java.util.SortedSet;
import java.util.concurrent.ConcurrentHashMap;
import org.dockbox.hartshorn.inject.ComponentKey;
import org.dockbox.hartshorn.inject.provider.InstantiationStrategy;
import org.dockbox.hartshorn.util.describe.ObjectDescriber;
import org.dockbox.hartshorn.util.option.Option;

/**
 * A delegating {@link AliasableBindingHierarchy} that delegates all calls to the wrapped
 * {@link BindingHierarchy}, except for aliasing calls. This allows for the addition of aliases to
 * an existing hierarchy, without affecting the underlying providers.
 *
 * @param <C> The type of the component that this hierarchy is for.
 *
 * @since 0.7.0
 *
 * @author Guus Lieben
 */
public class AliasableBindingHierarchyAdapter<C> implements AliasableBindingHierarchy<C>, BindingHierarchyWrapper<C> {

    private final Set<ComponentKey<? super C>> aliases = ConcurrentHashMap.newKeySet();
    private final BindingHierarchy<C> delegate;

    public AliasableBindingHierarchyAdapter(BindingHierarchy<C> delegate) {
        this.delegate = delegate;
    }

    @Override
    public void alias(ComponentKey<? super C> componentKey) {
        this.aliases.add(componentKey);
    }

    @Override
    public Set<ComponentKey<? super C>> aliases() {
        return Set.copyOf(this.aliases);
    }

    @Override
    public List<InstantiationStrategy<C>> strategies() {
        return this.delegate.strategies();
    }

    @Override
    public AliasableBindingHierarchy<C> add(InstantiationStrategy<C> strategy) {
        return this.currentOrNextAdapter(this.delegate.add(strategy));
    }

    @Override
    public AliasableBindingHierarchy<C> merge(BindingHierarchy<C> hierarchy) {
        AliasableBindingHierarchy<C> merged = this.currentOrNextAdapter(this.delegate.merge(hierarchy));
        if (hierarchy instanceof AliasableBindingHierarchy<C> aliasable) {
            aliasable.aliases().forEach(merged::alias);
        }
        return merged;
    }

    private AliasableBindingHierarchy<C> currentOrNextAdapter(BindingHierarchy<C> hierarchy) {
        if (hierarchy == this.delegate) {
            return this;
        } else {
            var adapter = new AliasableBindingHierarchyAdapter<>(hierarchy);
            adapter.aliases.addAll(this.aliases);
            return adapter;
        }
    }

    @Override
    public int size() {
        return this.delegate.size();
    }

    @Override
    public Option<? extends InstantiationStrategy<C>> get(int priority) {
        return this.delegate.get(priority);
    }

    @Override
    public int highestPriority() {
        return this.delegate.highestPriority();
    }

    @Override
    public SortedSet<Integer> priorities() {
        return this.delegate.priorities();
    }

    @Override
    public NavigableMap<Integer, InstantiationStrategy<C>> priorityProviders() {
        return this.delegate.priorityProviders();
    }

    @Override
    public ComponentKey<C> key() {
        return this.delegate.key();
    }

    @Override
    public <T> boolean isCompatible(ComponentKey<T> key) {
        return this.delegate.isCompatible(key) || this.aliases.stream().anyMatch(alias -> alias.equals(key));
    }

    @Override
    public Iterator<Map.Entry<Integer, InstantiationStrategy<C>>> iterator() {
        return this.delegate.iterator();
    }

    @Override
    public String toString() {
        return ObjectDescriber.of(this)
                .field("aliases", this.aliases)
                .field("delegate", this.delegate)
                .describe();
    }

    @Override
    public BindingHierarchy<C> delegate() {
        return this.delegate;
    }
}
