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

package org.dockbox.hartshorn.util.introspect.scan.classpath;

import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.dockbox.hartshorn.util.describe.ObjectDescriber;
import org.dockbox.hartshorn.util.introspect.scan.TypeCollectionException;
import org.dockbox.hartshorn.util.introspect.scan.TypeReference;
import org.dockbox.hartshorn.util.introspect.scan.TypeReferenceCollector;

/**
 * A {@link TypeReferenceCollector} that collects {@link TypeReference}s from a classpath. This
 * class is abstract, as it does not provide a mechanism for collecting {@link TypeReference}s.
 * Instead, it provides a caching mechanism that is shared between all instances of this class. This
 * caching mechanism is used to prevent the same classpath from being scanned multiple times.
 *
 * @since 0.4.13
 *
 * @author Guus Lieben
 */
public abstract class ClasspathTypeReferenceCollector implements TypeReferenceCollector {

    private record ScanKey(Class<?> collector, Set<String> included, Set<String> excluded) {}

    private static final ConcurrentMap<ScanKey, Set<TypeReference>> BATCH_CACHE = new ConcurrentHashMap<>();
    private final Set<String> packageNames;

    protected ClasspathTypeReferenceCollector(Set<String> packageNames) {
        this.packageNames = packageNames;
    }

    /**
     * Returns the package names that this collector is configured to scan.
     *
     * @return The package names that this collector is configured to scan.
     */
    public Set<String> packageNames() {
        return this.packageNames;
    }

    protected Set<String> excludePackages() {
        return Set.of();
    }

    @Override
    public Set<TypeReference> collect() throws TypeCollectionException {
        if (this.packageNames.isEmpty()) {
            return Set.of();
        }
        // Each scan covers the complete filter set. Reusing it for a single prefix leaks unrelated classes.
        var key = new ScanKey(this.getClass(), Set.copyOf(this.packageNames), Set.copyOf(this.excludePackages()));
        Set<TypeReference> cached = BATCH_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        Set<TypeReference> collected = Set.copyOf(this.createCache());
        Set<TypeReference> previous = BATCH_CACHE.putIfAbsent(key, collected);
        return previous == null ? collected : previous;
    }

    /**
     * Collects {@link TypeReference}s from the classpath. Implementations of this method are
     * expected to return a {@link Set} of {@link TypeReference}s that are found on the classpath.
     * Implementations are not expected to cache the result of this method, as the result is cached
     * internally by this class.
     *
     * @return A {@link Set} of {@link TypeReference}s that are found on the classpath.
     *
     * @throws TypeCollectionException If the collection of {@link TypeReference}s fails.
     */
    protected abstract Set<TypeReference> createCache() throws TypeCollectionException;

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ClasspathTypeReferenceCollector collector)) {
            return false;
        }
        return this.packageNames.equals(collector.packageNames);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.packageNames);
    }

    @Override
    public String toString() {
        return ObjectDescriber.of(this)
                .field("packageNames", this.packageNames())
                .describe();
    }
}
