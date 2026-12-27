package org.dockbox.hartshorn.test.annotations;

import org.dockbox.hartshorn.test.resources.TestResourceLocator;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Specifies the strategy for locating test resources associated with an annotation. This can be
 * used to define how test resources should be discovered for metadata that implies resources may be
 * required.
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
@Target(ElementType.ANNOTATION_TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface TestResourceStrategy {

    /**
     * The test resource locator classes that define the strategy for locating test resources.
     *
     * @return The test resource locator classes.
     */
    Class<? extends TestResourceLocator>[] value();
}
