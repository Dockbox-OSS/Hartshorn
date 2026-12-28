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

package org.dockbox.hartshorn.inject.provider.singleton;

import java.util.Collections;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import org.dockbox.hartshorn.inject.ComponentKey;
import org.dockbox.hartshorn.inject.ComponentKeyMatcher;
import org.dockbox.hartshorn.inject.ComponentKeyView;
import org.dockbox.hartshorn.inject.provider.ComponentObjectContainer;
import org.dockbox.hartshorn.inject.provider.ObjectContainer;
import org.dockbox.hartshorn.util.IllegalModificationException;
import org.dockbox.hartshorn.util.option.Option;

/**
 * A thread-safe {@link SingletonCache} implementation that supports priority-based singleton
 * registration, selection, and locking.
 *
 * <p>Singleton instances are grouped by their {@link ComponentKeyView} and indexed by priority.
 * Each priority can hold at most one instance and can be locked independently to prevent
 * replacement with a different instance.
 *
 * <p>Component keys are resolved using the configured {@link ComponentKeyMatcher}. The selection
 * strategy of the requested {@link ComponentKey} determines which instance is returned from the
 * first matching group of registrations.
 *
 * <p>This implementation is optimized for frequent lookups and infrequent modifications as it's
 * expected that binding reconfiguration will be at a minimal once an application has started.
 * Priority mappings are exposed to selection strategies through lazily initialized, unmodifiable
 * snapshots, allowing repeated lookups to proceed without acquiring locks. Modifications are
 * synchronized per component key, allowing unrelated registrations to be modified concurrently.
 *
 * @see SingletonCache
 * @see ComponentKeyMatcher
 * @see ComponentKeyView
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
public class ConcurrentSingletonCache implements SingletonCache {

    private final ConcurrentHashMap<ComponentKeyView<?>, Bucket> cache = new ConcurrentHashMap<>();
    private final ComponentKeyMatcher componentKeyMatcher;

    public ConcurrentSingletonCache(ComponentKeyMatcher componentKeyMatcher) {
        this.componentKeyMatcher = componentKeyMatcher;
    }

    @Override
    public void lock(ComponentKey<?> key, int priority) {
        Bucket bucket = this.cache.get(new ComponentKeyView<>(key));
        if (bucket == null) {
            throw new IllegalModificationException("Cannot lock a key that is not present in the cache");
        }
        bucket.lock(priority);
    }

    @Override
    public <T> void put(ComponentKey<T> key, int priority, T instance) throws IllegalModificationException {
        ComponentKeyView<T> view = new ComponentKeyView<>(key);
        Bucket bucket = this.cache.get(view);
        if (bucket == null) {
            // Publish only populated buckets. Buckets are never removed or replaced.
            Bucket candidate = new Bucket(view);
            candidate.put(key, priority, instance);
            bucket = this.cache.putIfAbsent(view, candidate);
            if (bucket == null) {
                return;
            }
        }
        bucket.put(key, priority, instance);
    }

    private <T> SingletonCacheEntry<?> resolve(ComponentKey<T> key) {
        for (Bucket bucket : this.cache.values()) {
            if (this.componentKeyMatcher.matches(key, bucket.view)) {
                return key.selectionStrategy().select(bucket.snapshot());
            }
        }
        return null;
    }

    @Override
    public <T> Option<ObjectContainer<T>> get(ComponentKey<T> key) {
        SingletonCacheEntry<?> entry = this.resolve(key);
        if (entry == null) {
            return Option.empty();
        }
        ComponentObjectContainer<T> container =
                ComponentObjectContainer.ofSingleton(key.type().cast(entry.instance()));
        container.priority(entry.priority());
        container.processed(true);
        return Option.of(container);
    }

    @Override
    public <T> boolean contains(ComponentKey<T> key) {
        return this.resolve(key) != null;
    }

    /**
     * Represents a singleton instance registered at a specific priority within a {@link Bucket}.
     * Each entry can be locked independently to prevent replacement with a different instance.
     *
     * <p>The priority and instance are immutable after construction. Access to the mutable lock
     * state is guarded by the owning bucket's monitor.
     *
     * @param <T> the type of the singleton instance
     *
     * @since 0.8.0
     *
     * @author Guus Lieben
     */
    protected static final class SingletonCacheEntry<T> {
        private final int priority;
        private final T instance;
        // Only accessed while holding the bucket monitor.
        private boolean locked;

        private SingletonCacheEntry(int priority, T instance) {
            this.priority = priority;
            this.instance = instance;
        }

        public int priority() {
            return this.priority;
        }

        public T instance() {
            return this.instance;
        }
    }

    /**
     * Groups singleton instances belonging to a single {@link ComponentKeyView}, indexed by their
     * priority. Each priority can hold at most one singleton instance.
     *
     * <p>Registrations and locking operations are synchronized on the bucket, allowing unrelated
     * component keys to be modified concurrently.
     *
     * <p>To optimize frequent lookups, the bucket maintains a lazily initialized, unmodifiable
     * snapshot of its priority mappings. Changes to these mappings invalidate the snapshot, which
     * is rebuilt on the next lookup. Subsequent lookups reuse the snapshot without acquiring the
     * bucket's monitor.
     *
     * <p>Changes to an entry's lock state do not invalidate the snapshot, as the lock state only
     * affects subsequent registrations and has no bearing on instance selection.
     *
     * @since 0.8.0
     *
     * @author Guus Lieben
     */
    protected static final class Bucket {
        private final ComponentKeyView<?> view;
        private final TreeMap<Integer, SingletonCacheEntry<?>> entries = new TreeMap<>();
        private volatile NavigableMap<Integer, SingletonCacheEntry<?>> snapshot;

        private Bucket(ComponentKeyView<?> view) {
            this.view = view;
        }

        private synchronized void lock(int priority) {
            SingletonCacheEntry<?> entry = this.entries.get(priority);
            if (entry != null) {
                entry.locked = true;
            }
        }

        private synchronized void put(ComponentKey<?> key, int priority, Object instance) {
            SingletonCacheEntry<?> existing = this.entries.get(priority);
            if (existing != null) {
                if (existing.instance() == instance) {
                    // A replacement registration starts unlocked, even for the same object.
                    existing.locked = false;
                    return;
                }
                if (existing.locked) {
                    throw new IllegalModificationException("Another instance is already stored for key '" + key + "'");
                }
            }
            this.entries.put(priority, new SingletonCacheEntry<>(priority, instance));
            this.snapshot = null;
        }

        // Selection runs outside the monitor. Strategies must treat the map as read-only.
        private NavigableMap<Integer, SingletonCacheEntry<?>> snapshot() {
            NavigableMap<Integer, SingletonCacheEntry<?>> current = this.snapshot;
            if (current != null) {
                return current;
            }
            synchronized (this) {
                // In case of concurrent modifications, re-check the snapshot inside the
                // synchronized block.
                current = this.snapshot;
                if (current == null) {
                    current = Collections.unmodifiableNavigableMap(new TreeMap<>(this.entries));
                    this.snapshot = current;
                }
                return current;
            }
        }
    }
}
