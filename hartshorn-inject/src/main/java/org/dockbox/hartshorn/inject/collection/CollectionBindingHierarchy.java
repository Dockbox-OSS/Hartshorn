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

package org.dockbox.hartshorn.inject.collection;

import java.util.Map;
import org.dockbox.hartshorn.inject.ComponentKey;
import org.dockbox.hartshorn.inject.binding.AbstractBindingHierarchy;
import org.dockbox.hartshorn.inject.binding.BindingHierarchy;
import org.dockbox.hartshorn.inject.provider.InstantiationStrategy;
import org.dockbox.hartshorn.util.option.Option;

/**
 * A specialized {@link AbstractBindingHierarchy} for {@link ComponentCollection} instances. The
 * primary difference being that this hierarchy is constrained to only permit
 * {@link CollectionInstantiationStrategy} instances which can delegate to zero or more other
 * {@link InstantiationStrategy}s.
 *
 * @param <T> the type of the elements in the collection
 *
 * @since 0.5.0
 *
 * @author Guus Lieben
 */
public class CollectionBindingHierarchy<T> extends AbstractBindingHierarchy<ComponentCollection<T>> {

    public CollectionBindingHierarchy(ComponentKey<ComponentCollection<T>> componentKey) {
        super(componentKey);
    }

    @Override
    public CollectionBindingHierarchy<T> merge(BindingHierarchy<ComponentCollection<T>> hierarchy) {
        CollectionBindingHierarchy<T> merged = new CollectionBindingHierarchy<>(this.key());
        merged.mergeProviders(this);
        merged.mergeProviders(hierarchy);
        return merged;
    }

    private void mergeProviders(BindingHierarchy<ComponentCollection<T>> hierarchy) {
        for (Map.Entry<Integer, InstantiationStrategy<ComponentCollection<T>>> entry : hierarchy) {
            if (entry.getValue() instanceof CollectionInstantiationStrategy<T> collectionStrategy) {
                this.getOrCreate(entry.getKey()).addAll(collectionStrategy.providers());
            } else {
                throw new IllegalArgumentException("Only CollectionInstantiationStrategy instances can be merged"
                        + " into a CollectionBindingHierarchy");
            }
        }
    }

    @Override
    public BindingHierarchy<ComponentCollection<T>> add(InstantiationStrategy<ComponentCollection<T>> strategy) {
        if (strategy instanceof CollectionInstantiationStrategy<T>) {
            return super.add(strategy);
        } else {
            throw new IllegalArgumentException(
                    "Only CollectionInstantiationStrategy instances can be added" + " to a CollectionBindingHierarchy");
        }
    }

    @Override
    public Option<CollectionInstantiationStrategy<T>> get(int priority) {
        return super.get(priority).map(strategy -> (CollectionInstantiationStrategy<T>) strategy);
    }

    /**
     * Returns the collection strategy at the given priority, registering an empty one if absent.
     *
     * @param priority the priority to register
     * @return the existing or newly registered strategy
     */
    public CollectionInstantiationStrategy<T> getOrCreate(int priority) {
        return getOrCreate(this, priority);
    }

    static <T> CollectionInstantiationStrategy<T> getOrCreate(
            BindingHierarchy<ComponentCollection<T>> hierarchy, int priority) {
        var existing = hierarchy.get(priority);
        if (existing.absent()) {
            var strategy = new CollectionInstantiationStrategy<T>(priority);
            hierarchy.add(strategy);
            return strategy;
        }
        if (existing.get() instanceof CollectionInstantiationStrategy<T> collection) {
            return collection;
        }
        throw new IllegalStateException("Expected a collection strategy at priority " + priority);
    }
}
