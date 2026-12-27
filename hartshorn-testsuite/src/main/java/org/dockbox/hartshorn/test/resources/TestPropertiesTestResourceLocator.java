package org.dockbox.hartshorn.test.resources;

import org.dockbox.hartshorn.launchpad.properties.PropertiesSource;
import org.dockbox.hartshorn.launchpad.resources.ClassPathResourceLookupStrategy;
import org.dockbox.hartshorn.launchpad.resources.StrategyResourceLookup;

import java.lang.reflect.AnnotatedElement;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Locates test resources based on the {@link PropertiesSource} annotation. Each property source
 * prefixed with the classpath strategy will be located as test resources.
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
public class TestPropertiesTestResourceLocator implements TestResourceLocator {

    private static final String CLASSPATH_PREFIX = ClassPathResourceLookupStrategy.NAME + StrategyResourceLookup.STRATEGY_SEPARATOR;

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
