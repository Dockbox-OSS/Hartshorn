package org.dockbox.hartshorn.test.resources;

import java.lang.reflect.AnnotatedElement;
import java.util.Set;

/**
 * Locates test resources for a given annotated element.
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
public interface TestResourceLocator {

    /**
     * Locates test resources for the given annotated element.
     *
     * @param element The annotated element to locate test resources for.
     * @return A set of test resource locations.
     */
    Set<String> locateTestResources(AnnotatedElement element);
}
