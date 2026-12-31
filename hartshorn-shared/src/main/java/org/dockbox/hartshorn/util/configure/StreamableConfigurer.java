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

package org.dockbox.hartshorn.util.configure;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;
import org.dockbox.hartshorn.context.DefaultContext;
import org.dockbox.hartshorn.context.SingleElementContext;
import org.dockbox.hartshorn.util.configure.RegistrationOrder.Constraint;
import org.dockbox.hartshorn.util.configure.RegistrationOrder.Entry;

/**
 * A {@link Configurer} that can be used to configure a collection of objects. Each object is
 * represented by a {@link ContextualInitializer} that can be used to initialize the object with a
 * given input.
 *
 * @param <I> the type of the input
 * @param <T> the type of the output
 *
 * @since 0.5.0
 *
 * @author Guus Lieben
 */
public class StreamableConfigurer<I, T> extends DefaultContext implements Configurer {

    private final List<Entry<ContextualInitializer<I, T>>> objects = new CopyOnWriteArrayList<>();

    /**
     * Creates a new {@link StreamableConfigurer} instance. Protected to prevent direct
     * instantiation outside of extending classes and static factory methods.
     */
    protected StreamableConfigurer() {}

    /**
     * Creates a new {@link StreamableConfigurer} instance without any initializers.
     *
     * @param <I> the type of the input
     * @param <T> the type of the output
     * @return the new instance
     */
    public static <I, T> StreamableConfigurer<I, T> empty() {
        return new StreamableConfigurer<>();
    }

    /**
     * Creates a new {@link StreamableConfigurer} instance with the given objects. The objects are
     * expected to be fully configured, and will not be modified by the configurer or a given input
     * value.
     *
     * @param objects the objects to add
     * @param <I>     the type of the input
     * @param <O>     the type of the output
     * @return the new instance
     */
    @SafeVarargs
    public static <I, O> StreamableConfigurer<I, O> of(O... objects) {
        StreamableConfigurer<I, O> configurer = StreamableConfigurer.empty();
        return configurer.addAll(objects);
    }

    /**
     * Creates a new {@link StreamableConfigurer} instance with the given objects. The objects are
     * expected to be fully configured, and will not be modified by the configurer or a given input
     * value.
     *
     * @param objects the objects to add
     * @param <I>     the type of the input
     * @param <O>     the type of the output
     * @return the new instance
     */
    public static <I, O> StreamableConfigurer<I, O> of(Iterable<? extends O> objects) {
        StreamableConfigurer<I, O> configurer = StreamableConfigurer.empty();
        return configurer.addAll(objects);
    }

    /**
     * Creates a new {@link StreamableConfigurer} instance with the given initializer. The
     * initializer will be added as the only initializer to the configurer.
     *
     * @param initializer the initializer to add
     * @param <I>         the type of the input
     * @param <O>         the type of the output
     * @return the new instance
     */
    public static <I, O> StreamableConfigurer<I, O> ofInitializer(ContextualInitializer<I, O> initializer) {
        StreamableConfigurer<I, O> configurer = StreamableConfigurer.empty();
        return configurer.add(initializer);
    }

    /**
     * Starts a registration identified by its exact class.
     *
     * @param type the class of the registration
     * @param <S> the value type associated with the key
     */
    public <S extends T> Registration<S> register(Class<S> type) {
        return this.register(RegistrationKey.of(type));
    }

    /**
     * Starts a registration. Its key must be unique when added.
     *
     * @param key the key of the registration
     * @param <S> the value type associated with the key
     */
    public <S extends T> Registration<S> register(RegistrationKey<S> key) {
        return new Registration<>(Objects.requireNonNull(key));
    }

    /**
     * Removes the registration identified by this exact class, if present.
     *
     * @param type the class of the registration
     */
    public StreamableConfigurer<I, T> removeRegistration(Class<? extends T> type) {
        return this.removeRegistration(RegistrationKey.of(type));
    }

    /**
     * Removes the registration identified by this key, if present.
     *
     * @param key the key of the registration
     */
    public StreamableConfigurer<I, T> removeRegistration(RegistrationKey<? extends T> key) {
        Objects.requireNonNull(key);
        synchronized (this.objects) {
            this.objects.removeIf(entry -> key.equals(entry.key()));
        }
        return this;
    }

    /**
     * Adds the given object to the configurer. The object is expected to be fully configured, and
     * will not be modified by the configurer or a given input value.
     *
     * @param object the object to add
     * @return the configurer
     */
    public StreamableConfigurer<I, T> add(T object) {
        this.objects.add(new Entry<>(ContextualInitializer.of(object)));
        return this;
    }

    /**
     * Adds the given initializer to the configurer. The initializer will be wrapped in a
     * {@link ContextualInitializer} that will ignore the input value. The result of the initializer
     * is expected to be fully configured, and will not be modified by the configurer or a given
     * input value.
     *
     * @param initializer the initializer to add
     * @return the configurer
     */
    public StreamableConfigurer<I, T> add(Initializer<T> initializer) {
        this.objects.add(new Entry<>(ContextualInitializer.of(initializer)));
        return this;
    }

    /**
     * Adds the given initializer to the configurer.
     *
     * @param initializer the initializer to add
     * @return the configurer
     */
    public StreamableConfigurer<I, T> add(ContextualInitializer<I, T> initializer) {
        this.objects.add(new Entry<>(initializer));
        return this;
    }

    /**
     * Inserts the given object at the specified index in the configurer.
     *
     * @param index the index at which to insert the object
     * @param object the object to insert
     * @return the configurer
     */
    public StreamableConfigurer<I, T> insert(int index, T object) {
        return this.insert(index, ContextualInitializer.of(object));
    }

    /**
     * Inserts the given initializer at the specified index in the configurer.
     *
     * @param index the index at which to insert the initializer
     * @param initializer the initializer to insert
     * @return the configurer
     */
    public StreamableConfigurer<I, T> insert(int index, Initializer<T> initializer) {
        return this.insert(index, ContextualInitializer.of(initializer));
    }

    /**
     * Inserts the given initializer at the specified index in the configurer.
     *
     * @param index the index at which to insert the initializer
     * @param initializer the initializer to insert
     * @return the configurer
     */
    public StreamableConfigurer<I, T> insert(int index, ContextualInitializer<I, T> initializer) {
        synchronized (this.objects) {
            if (index < 0 || index > this.objects.size()) {
                throw new IndexOutOfBoundsException("Index out of bounds: " + index);
            }
            this.objects.add(index, new Entry<>(initializer));
        }
        return this;
    }

    /**
     * Adds all given objects to the configurer. The objects are expected to be fully configured,
     * and will not be modified by the configurer or a given input value.
     *
     * @param objects the objects to add
     * @return the configurer
     */
    @SafeVarargs
    public final StreamableConfigurer<I, T> addAll(T... objects) {
        for (T object : objects) {
            this.add(object);
        }
        return this;
    }

    /**
     * Adds all given objects to the configurer. The objects are expected to be fully configured,
     * and will not be modified by the configurer or a given input value.
     *
     * @param objects the objects to add
     * @return the configurer
     */
    public StreamableConfigurer<I, T> addAll(Collection<T> objects) {
        for (T object : objects) {
            this.add(object);
        }
        return this;
    }

    /**
     * Adds all given initializers to the configurer. The initializers will be wrapped in
     * {@link ContextualInitializer}s that will ignore the input value. The result of each
     * initializer is expected to be fully configured, and will not be modified by the configurer or
     * a given input value.
     *
     * @param initializers the initializers to add
     * @return the configurer
     */
    @SafeVarargs
    public final StreamableConfigurer<I, T> addAll(Initializer<T>... initializers) {
        for (Initializer<T> initializer : initializers) {
            this.add(initializer);
        }
        return this;
    }

    /**
     * Adds all given initializers to the configurer.
     *
     * @param initializers the initializers to add
     * @return the configurer
     */
    @SafeVarargs
    public final StreamableConfigurer<I, T> addAll(ContextualInitializer<I, T>... initializers) {
        for (ContextualInitializer<I, T> resolver : initializers) {
            this.add(resolver);
        }
        return this;
    }

    /**
     * Adds all given objects to the configurer. The objects are expected to be fully configured,
     * and will not be modified by the configurer or a given input value.
     *
     * @param objects the objects to add
     * @return the configurer
     */
    public StreamableConfigurer<I, T> addAll(Iterable<? extends T> objects) {
        for (T object : objects) {
            this.add(object);
        }
        return this;
    }

    /**
     * Removes the given initializer from the configurer. If the initializer is not present in the
     * configurer, no action is taken.
     *
     * @param initializer the initializer to remove
     * @return the configurer
     */
    public StreamableConfigurer<I, T> remove(ContextualInitializer<I, T> initializer) {
        synchronized (this.objects) {
            for (Entry<ContextualInitializer<I, T>> entry : this.objects) {
                if (Objects.equals(initializer, entry.value()) || Objects.equals(initializer, entry.source())) {
                    this.objects.remove(entry);
                    break;
                }
            }
        }
        return this;
    }

    /**
     * Removes all initializers from the configurer.
     *
     * @return the configurer
     */
    public StreamableConfigurer<I, T> clear() {
        synchronized (this.objects) {
            this.objects.clear();
        }
        return this;
    }

    /**
     * Returns a snapshot of initializers in dependency order. Among eligible registrations,
     * those following the most recently emitted explicit after-target take priority.
     * Ties use original list position. Indexed insertion refers to the underlying list.
     *
     * @return a stream of all initializers
     * @throws IllegalStateException if a required target is missing or ordering is cyclic
     */
    public Stream<ContextualInitializer<I, T>> stream() {
        return RegistrationOrder.resolve(List.copyOf(this.objects)).stream().map(Entry::value);
    }

    /**
     * Initializes all objects in the configurer with the given input value. Initializers run in stream order.
     * Duplicate and {@code null} values are permitted in the result.
     *
     * @param input the input value
     * @return a list of all initialized objects
     */
    public List<T> initialize(SingleElementContext<? extends I> input) {
        return this.stream().map(resolver -> resolver.initialize(input)).toList();
    }

    /**
     * Collects ordering constraints until add is called. Targets can be registered later.
     * After constraints prefer placement immediately after their target when dependencies allow.
     * Before constraints only require precedence. The builder is thread-confined.
     *
     * @param <S> the value type associated with the key
     *
     * @since 0.8.0
     *
     * @author Guus Lieben
     */
    public final class Registration<S extends T> {

        private final RegistrationKey<S> key;
        private final List<Constraint> constraints = new ArrayList<>();

        private Registration(RegistrationKey<S> key) {
            this.key = key;
        }

        /**
         * Orders this registration before the target. A missing target fails at stream creation.
         *
         * @param target the target to order before
         */
        public Registration<S> before(Class<? extends T> target) {
            return this.before(RegistrationKey.of(target));
        }

        /**
         * Orders this registration before the target. A missing target fails at stream creation.
         *
         * @param target the target to order before
         */
        public Registration<S> before(RegistrationKey<? extends T> target) {
            this.constraints.add(new Constraint(Objects.requireNonNull(target), true, false));
            return this;
        }

        /**
         * Orders this registration before the target if present.
         *
         * @param target the target to order before
         */
        public Registration<S> beforeIfPresent(Class<? extends T> target) {
            return this.beforeIfPresent(RegistrationKey.of(target));
        }

        /**
         * Orders this registration before the target if present.
         *
         * @param target the target to order before
         */
        public Registration<S> beforeIfPresent(RegistrationKey<? extends T> target) {
            this.constraints.add(new Constraint(Objects.requireNonNull(target), true, true));
            return this;
        }

        /**
         * Orders this registration after the target. A missing target fails at stream creation.
         *
         * @param target the target to order after
         */
        public Registration<S> after(Class<? extends T> target) {
            return this.after(RegistrationKey.of(target));
        }

        /**
         * Orders this registration after the target. A missing target fails at stream creation.
         *
         * @param target the target to order after
         */
        public Registration<S> after(RegistrationKey<? extends T> target) {
            this.constraints.add(new Constraint(Objects.requireNonNull(target), false, false));
            return this;
        }

        /**
         * Orders this registration after the target if present.
         *
         * @param target the target to order after
         */
        public Registration<S> afterIfPresent(Class<? extends T> target) {
            return this.afterIfPresent(RegistrationKey.of(target));
        }

        /**
         * Orders this registration after the target if present.
         *
         * @param target the target to order after
         */
        public Registration<S> afterIfPresent(RegistrationKey<? extends T> target) {
            this.constraints.add(new Constraint(Objects.requireNonNull(target), false, true));
            return this;
        }

        /**
         * Registers an existing object.
         *
         * @param object the object to register
         */
        public StreamableConfigurer<I, T> add(S object) {
            return this.add(ContextualInitializer.of(object));
        }

        /**
         * Registers a lazy initializer that ignores the context.
         *
         * @param initializer the initializer to register
         */
        public StreamableConfigurer<I, T> add(Initializer<? extends S> initializer) {
            Objects.requireNonNull(initializer);
            return this.add(_ -> initializer.initialize());
        }

        /**
         * Commits this registration without invoking the initializer.
         *
         * @param initializer the initializer to register
         */
        public StreamableConfigurer<I, T> add(ContextualInitializer<I, ? extends S> initializer) {
            Objects.requireNonNull(initializer);
            synchronized (objects) {
                if (objects.stream().anyMatch(entry -> this.key.equals(entry.key()))) {
                    throw new IllegalArgumentException("Duplicate registration: " + this.key);
                }
                objects.add(new Entry<>(this.key, initializer::initialize, initializer, this.constraints));
            }
            return StreamableConfigurer.this;
        }
    }
}
