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

package org.dockbox.hartshorn.test.resources;

import java.lang.reflect.AnnotatedElement;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.dockbox.hartshorn.launchpad.properties.PropertiesSource;
import org.dockbox.hartshorn.launchpad.resources.ClassPathResourceLookupStrategy;
import org.dockbox.hartshorn.launchpad.resources.StrategyResourceLookup;

/**
 * Locates test resources based on the {@link PropertiesSource} annotation. Each property source
 * prefixed with the classpath strategy will be located as test resources.
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
public class TestPropertiesTestResourceLocator implements TestResourceLocator {

    private static final String CLASSPATH_PREFIX =
            ClassPathResourceLookupStrategy.NAME + StrategyResourceLookup.STRATEGY_SEPARATOR;

    @Override
    public Set<String> locateTestResources(AnnotatedElement element) {
        if (element.isAnnotationPresent(PropertiesSource.class)) {
            return Arrays.stream(element.getAnnotation(PropertiesSource.class).value())
                    .filter(source -> source.startsWith(CLASSPATH_PREFIX))
                    .map(source -> source.substring(CLASSPATH_PREFIX.length()))
                    .collect(Collectors.toSet());
        }
        return Set.of();
    }
}
