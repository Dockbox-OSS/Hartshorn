package org.dockbox.hartshorn.test.resources;

import org.dockbox.hartshorn.test.annotations.TestResources;

import java.lang.reflect.AnnotatedElement;
import java.util.Set;

/**
 * Locates test resources based on the {@link TestResources} annotation. Resource names are passed
 * as-is from the annotation.
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
public class TestResourcesTestResourceLocator implements TestResourceLocator{

    @Override
    public Set<String> locateTestResources(AnnotatedElement element) {
        if (element.isAnnotationPresent(TestResources.class)) {
            return Set.of(element.getAnnotation(TestResources.class).value());
        }
        return Set.of();
    }
}
