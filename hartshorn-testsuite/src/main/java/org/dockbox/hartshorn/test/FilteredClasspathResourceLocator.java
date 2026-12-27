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

package org.dockbox.hartshorn.test;

import java.io.IOException;
import java.net.URI;
import java.util.Set;
import org.dockbox.hartshorn.launchpad.environment.ClasspathResourceLocator;
import org.dockbox.hartshorn.util.option.Option;

/**
 * A {@link ClasspathResourceLocator} that filters resources based on a set of exposed resource
 * names. Only resources whose names match the exposed resources (or their prefixes ending with '*')
 * are accessible. Delegates actual resource loading to the provided delegate.
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
public class FilteredClasspathResourceLocator implements ClasspathResourceLocator {

    private final Set<String> exposedResources;
    private final ClasspathResourceLocator delegate;

    public FilteredClasspathResourceLocator(Set<String> exposedResources, ClasspathResourceLocator delegate) {
        this.exposedResources = exposedResources;
        this.delegate = delegate;
    }

    @Override
    public Option<URI> resource(String name) throws IOException {
        if (this.isExposed(name)) {
            return Option.of(this.delegate.resource(name).orElse(null));
        }
        return Option.empty();
    }

    @Override
    public Set<URI> resources(String name) throws IOException {
        if (this.isExposed(name)) return this.delegate.resources(name);
        return Set.of();
    }

    private boolean isExposed(String name) {
        for (String resource : this.exposedResources) {
            if (resource.equals(name)
                    || (resource.endsWith("*") && name.startsWith(resource.substring(0, resource.length() - 2)))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public URI classpathUri() {
        return this.delegate.classpathUri();
    }
}
