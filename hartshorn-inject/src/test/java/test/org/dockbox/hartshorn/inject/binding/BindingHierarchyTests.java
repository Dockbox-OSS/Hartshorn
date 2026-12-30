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

package test.org.dockbox.hartshorn.inject.binding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map.Entry;
import java.util.concurrent.atomic.AtomicInteger;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.dockbox.hartshorn.inject.ComponentKey;
import org.dockbox.hartshorn.inject.IllegalScopeException;
import org.dockbox.hartshorn.inject.SimpleComponentKeyMatcher;
import org.dockbox.hartshorn.inject.annotations.Priority;
import org.dockbox.hartshorn.inject.binding.AliasableBindingHierarchyAdapter;
import org.dockbox.hartshorn.inject.binding.BindingHierarchy;
import org.dockbox.hartshorn.inject.binding.DefaultBindingAliasNormalizer;
import org.dockbox.hartshorn.inject.binding.HierarchicalBinder;
import org.dockbox.hartshorn.inject.binding.HierarchyBindingFunction;
import org.dockbox.hartshorn.inject.binding.NativePrunableBindingHierarchy;
import org.dockbox.hartshorn.inject.binding.SubscribableBindingHierarchy;
import org.dockbox.hartshorn.inject.collection.CollectionBindingHierarchy;
import org.dockbox.hartshorn.inject.collection.HierarchyCollectorBindingFunction;
import org.dockbox.hartshorn.inject.provider.CompositeInstantiationStrategy;
import org.dockbox.hartshorn.inject.provider.InstantiationStrategy;
import org.dockbox.hartshorn.inject.provider.PrototypeConstructorInstantiationStrategy;
import org.dockbox.hartshorn.inject.provider.SingletonInstantiationStrategy;
import org.dockbox.hartshorn.inject.provider.singleton.ConcurrentSingletonCache;
import org.dockbox.hartshorn.inject.scope.DirectScopeKey;
import org.dockbox.hartshorn.inject.scope.Scope;
import org.dockbox.hartshorn.util.option.Option;
import org.junit.jupiter.api.Test;

class BindingHierarchyTests {

    private HierarchicalBinder binder() {
        return new TestHierarchicalBinder();
    }

    @Test
    void collectedTypesInheritTheCollectionPriority() {
        var hierarchy = new CollectionBindingHierarchy<>(ComponentKey.collect(LocalContract.class));
        var collector = new HierarchyCollectorBindingFunction<>(this.binder(), hierarchy, 42);

        collector.type(LocalObject.class);

        assertThat(hierarchy.get(42).get().providers())
                .extracting(InstantiationStrategy::priority)
                .containsExactly(42);
    }

    @Test
    void publicViewsCannotBypassHierarchyUpdates() {
        var hierarchy = new NativePrunableBindingHierarchy<>(ComponentKey.of(String.class));
        var strategy = new SingletonInstantiationStrategy<>("value", 1);
        hierarchy.add(strategy);

        assertThatThrownBy(() -> hierarchy.priorityProviders().put(2, strategy))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> hierarchy.priorities().clear()).isInstanceOf(UnsupportedOperationException.class);
        var iterator = hierarchy.iterator();
        var entry = iterator.next();
        assertThatThrownBy(() -> entry.setValue(strategy)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(iterator::remove).isInstanceOf(UnsupportedOperationException.class);
        assertThat(hierarchy.priorities()).containsExactly(1);
    }

    @Test
    void inspectingAMissingCollectionPriorityDoesNotRegisterIt() {
        var hierarchy = new CollectionBindingHierarchy<>(ComponentKey.collect(String.class));
        assertThat(hierarchy.get(42).absent()).isTrue();
        assertThat(hierarchy.size()).isZero();

        var strategy = hierarchy.getOrCreate(42);
        assertThat(hierarchy.getOrCreate(42)).isSameAs(strategy);
        assertThat(hierarchy.highestPriority()).isEqualTo(42);
    }

    @Test
    void installedBindingsKeepAliasesInTheChildScope() throws IllegalScopeException {
        var binder = new TestHierarchicalBinder();
        var scope = DirectScopeKey.of(Scope.class);
        var alias = ComponentKey.of(CharSequence.class);
        binder.bind(String.class)
                .installTo(scope)
                .alias(alias)
                .processAfterInitialization(false)
                .singleton("child");

        var modules = binder.resolveScopeModuleContext().get();
        var installed = modules.hierarchy(scope, ComponentKey.of(String.class));
        assertThat(installed.isCompatible(alias)).isTrue();
        assertThat(installed.size()).isOne();
        assertThat(binder.hierarchy(ComponentKey.of(String.class)).isCompatible(alias))
                .isFalse();
    }

    @Test
    void mergingPreservesAliasesFromBothHierarchies() {
        var key = ComponentKey.of(String.class);
        var left = new AliasableBindingHierarchyAdapter<>(new NativePrunableBindingHierarchy<>(key));
        var right = new AliasableBindingHierarchyAdapter<>(new NativePrunableBindingHierarchy<>(key));
        var sequence = ComponentKey.of(CharSequence.class);
        var object = ComponentKey.of(Object.class);
        left.alias(sequence);
        right.alias(object);

        var merged = left.merge(right);

        assertThat(merged.isCompatible(sequence)).isTrue();
        assertThat(merged.isCompatible(object)).isTrue();
        assertThat(left.aliases()).containsExactly(sequence);
        assertThat(right.aliases()).containsExactly(object);
    }

    @Test
    void mergingSubscribedHierarchiesLeavesTheOriginalSubscriptionUntouched() {
        var key = ComponentKey.of(String.class);
        var updates = new AtomicInteger();
        var original = new SubscribableBindingHierarchy<>(
                new NativePrunableBindingHierarchy<>(key), ignored -> updates.incrementAndGet());
        var incoming = new NativePrunableBindingHierarchy<>(key);
        incoming.add(new SingletonInstantiationStrategy<>("value", 1));

        var merged = original.merge(incoming);
        merged.add(new SingletonInstantiationStrategy<>("other", 2));

        assertThat(merged.size()).isEqualTo(2);
        assertThat(original.size()).isZero();
        assertThat(incoming.size()).isOne();
        assertThat(updates.get()).isZero();
    }

    @Test
    void unprocessedSingletonsAreCachedUnderTheirAliases() {
        var binder = new TestHierarchicalBinder();
        var key = ComponentKey.of(String.class);
        var alias = ComponentKey.of(CharSequence.class);
        var hierarchy = new SubscribableBindingHierarchy<>(new NativePrunableBindingHierarchy<>(key), ignored -> {});
        var cache = new ConcurrentSingletonCache(SimpleComponentKeyMatcher.create(binder.configuration()));
        var binding = new HierarchyBindingFunction<>(
                hierarchy,
                binder,
                cache,
                binder.scope(),
                binder.resolveScopeModuleContext().get(),
                new DefaultBindingAliasNormalizer());

        binding.alias(alias).processAfterInitialization(false).singleton("value");

        assertThat(hierarchy.aliases()).contains(alias);
        assertThat(cache.contains(alias)).isTrue();
    }

    @Test
    void pruningThroughAnAliasAdapterNotifiesOnlyOnRemoval() {
        var delegate = new NativePrunableBindingHierarchy<>(ComponentKey.of(String.class));
        for (int priority = 1; priority <= 3; priority++) {
            delegate.add(new SingletonInstantiationStrategy<>("value", priority));
        }
        var updates = new AtomicInteger();
        var hierarchy = new SubscribableBindingHierarchy<>(delegate, ignored -> updates.incrementAndGet());

        assertThat(hierarchy.prune(2)).isTrue();
        assertThat(hierarchy.prune(2)).isFalse();
        assertThat(hierarchy.pruneAbove(2)).isOne();
        assertThat(hierarchy.pruneBelow(2)).isOne();
        assertThat(delegate.size()).isZero();
        assertThat(updates.get()).isEqualTo(3);
    }

    @Test
    void bulkPruningPreservesTheBoundaryAndCountsRemovedProviders() {
        var hierarchy = new NativePrunableBindingHierarchy<>(ComponentKey.of(String.class));
        for (int priority = -2; priority <= 2; priority++) {
            hierarchy.add(new SingletonInstantiationStrategy<>("value", priority));
        }

        assertThat(hierarchy.pruneAbove(0)).isEqualTo(2);
        assertThat(hierarchy.priorities()).containsExactly(-2, -1, 0);
        assertThat(hierarchy.pruneBelow(0)).isEqualTo(2);
        assertThat(hierarchy.priorities()).containsExactly(0);
        assertThat(hierarchy.pruneBelow(0)).isZero();
    }

    @Test
    void classBindingsRetainConfiguredPriorities() {
        HierarchicalBinder binder = this.binder();
        binder.bind(LocalObject.class).priority(42).to(LocalObject.class);
        binder.bind(LocalObject.class).priority(43).lazySingleton(LocalObject.class);

        assertThat(binder.hierarchy(ComponentKey.of(LocalObject.class)).priorities())
                .containsExactly(42, 43);
    }

    @Test
    void mergingCollectionsCombinesProvidersWithoutModifyingSources() {
        var key = ComponentKey.collect(String.class);
        var child = new CollectionBindingHierarchy<>(key);
        var parent = new CollectionBindingHierarchy<>(key);
        int priority = Priority.DEFAULT_PRIORITY;
        var local = new SingletonInstantiationStrategy<>("child", priority);
        var global = new SingletonInstantiationStrategy<>("parent", priority);
        child.getOrCreate(priority).add(local);
        parent.getOrCreate(priority).add(global);

        var merged = child.merge(parent);
        assertThat(merged.get(priority).get().providers()).containsExactlyInAnyOrder(local, global);
        var repeated = merged.merge(parent);
        assertThat(repeated.get(priority).get().providers()).containsExactlyInAnyOrder(local, global);

        merged.get(priority).get().clear();
        assertThat(child.get(priority).get().providers()).containsExactly(local);
        assertThat(parent.get(priority).get().providers()).containsExactly(global);
    }

    @Test
    void mergingCollectionsKeepsDistinctPrioritiesSeparate() {
        var key = ComponentKey.collect(String.class);
        var child = new CollectionBindingHierarchy<>(key);
        var parent = new CollectionBindingHierarchy<>(key);
        var local = new SingletonInstantiationStrategy<>("child", 1);
        var global = new SingletonInstantiationStrategy<>("parent", 2);
        child.getOrCreate(1).add(local);
        parent.getOrCreate(2).add(global);

        var merged = child.merge(parent);
        assertThat(merged.priorityProviders()).containsOnlyKeys(1, 2);
        assertThat(merged.get(1).get().providers()).containsExactly(local);
        assertThat(merged.get(2).get().providers()).containsExactly(global);
    }

    @Test
    void iteratorIsSorted() {
        BindingHierarchy<Contract> hierarchy = new NativePrunableBindingHierarchy<>(ComponentKey.of(Contract.class));
        hierarchy.add(
                PrototypeConstructorInstantiationStrategy.<Contract>forSingleton(ComponentKey.of(ImplementationA.class))
                        .priority(0));
        hierarchy.add(
                PrototypeConstructorInstantiationStrategy.<Contract>forSingleton(ComponentKey.of(ImplementationB.class))
                        .priority(1));
        hierarchy.add(
                PrototypeConstructorInstantiationStrategy.<Contract>forSingleton(ComponentKey.of(ImplementationC.class))
                        .priority(2));

        int next = 2;
        for (Entry<Integer, InstantiationStrategy<Contract>> entry : hierarchy) {
            Integer priority = entry.getKey();
            assertThat(priority.intValue()).isEqualTo(next);
            next--;
        }
    }

    @Test
    void priorityBindingsAreRetainedAndAccessible() {
        ComponentKey<Contract> key = ComponentKey.of(Contract.class);
        HierarchicalBinder binder = this.binder();

        BindingHierarchy<Contract> secondHierarchy = new NativePrunableBindingHierarchy<>(key);
        secondHierarchy.add(
                PrototypeConstructorInstantiationStrategy.<Contract>forSingleton(ComponentKey.of(ImplementationC.class))
                        .priority(2));

        BindingHierarchy<Contract> merged = binder.hierarchy(key)
                .add(PrototypeConstructorInstantiationStrategy.<Contract>forSingleton(
                                ComponentKey.of(ImplementationA.class))
                        .priority(0))
                .add(PrototypeConstructorInstantiationStrategy.<Contract>forSingleton(
                                ComponentKey.of(ImplementationB.class))
                        .priority(1))
                .merge(secondHierarchy);

        assertThat(binder.hierarchy(key).size()).isEqualTo(2);
        binder.bind(merged);
        BindingHierarchy<Contract> hierarchy = binder.hierarchy(key);
        assertThat(hierarchy).isNotNull();

        assertThat(hierarchy.size()).isEqualTo(3);

        Option<? extends InstantiationStrategy<Contract>> priorityZero = hierarchy.get(0);
        assertThat(priorityZero)
                .asInstanceOf(InstanceOfAssertFactories.type(Option.class))
                .matches(Option::present)
                .extracting(Option::get)
                .asInstanceOf(InstanceOfAssertFactories.type(PrototypeConstructorInstantiationStrategy.class))
                .extracting(PrototypeConstructorInstantiationStrategy::type)
                .isSameAs(ImplementationA.class);

        Option<? extends InstantiationStrategy<Contract>> priorityOne = hierarchy.get(1);
        assertThat(priorityOne)
                .asInstanceOf(InstanceOfAssertFactories.type(Option.class))
                .matches(Option::present)
                .extracting(Option::get)
                .asInstanceOf(InstanceOfAssertFactories.type(PrototypeConstructorInstantiationStrategy.class))
                .extracting(PrototypeConstructorInstantiationStrategy::type)
                .isSameAs(ImplementationB.class);

        Option<? extends InstantiationStrategy<Contract>> priorityTwo = hierarchy.get(2);
        assertThat(priorityTwo)
                .asInstanceOf(InstanceOfAssertFactories.type(Option.class))
                .matches(Option::present)
                .extracting(Option::get)
                .asInstanceOf(InstanceOfAssertFactories.type(PrototypeConstructorInstantiationStrategy.class))
                .extracting(PrototypeConstructorInstantiationStrategy::type)
                .isSameAs(ImplementationC.class);
    }

    @Test
    void contextCreatesHierarchy() {
        HierarchicalBinder binder = this.binder();
        binder.bind(LocalContract.class).to(LocalObject.class);

        BindingHierarchy<LocalContract> hierarchy = binder.hierarchy(ComponentKey.of(LocalContract.class));
        assertThat(hierarchy).isNotNull();
        assertThat(hierarchy.size()).isOne();

        Option<? extends InstantiationStrategy<LocalContract>> provider = hierarchy.get(Priority.DEFAULT_PRIORITY);
        assertThat(provider.present()).isTrue();

        InstantiationStrategy<LocalContract> contractStrategy = provider.get();
        if (contractStrategy instanceof CompositeInstantiationStrategy<LocalContract> composite) {
            // If the provider is composed, we need to get the actual provider from it
            contractStrategy = composite.provider();
        }

        assertThat(contractStrategy)
                .asInstanceOf(InstanceOfAssertFactories.type(PrototypeConstructorInstantiationStrategy.class))
                .extracting(PrototypeConstructorInstantiationStrategy::type)
                .isSameAs(LocalObject.class);
    }

    interface LocalContract {}

    static class LocalObject implements LocalContract {}

    private interface Contract {}

    private static class ImplementationA implements Contract {}

    private static class ImplementationB implements Contract {}

    private static class ImplementationC implements Contract {}

    @SuppressWarnings("unused")
    private @interface VersionQualifier {
        Version value();
    }

    private enum Version {
        V1,
        V2
    }
}
