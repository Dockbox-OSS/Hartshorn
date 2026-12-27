package org.dockbox.hartshorn.test.annotations;

import org.dockbox.hartshorn.launchpad.environment.ClasspathResourceLocator;
import org.dockbox.hartshorn.launchpad.resources.Resources;
import org.dockbox.hartshorn.test.resources.TestResourcesTestResourceLocator;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Specifies the test resources to be included for the annotated test class or method. Note that
 * this only affects resources accessed through the {@link ClasspathResourceLocator}, access through
 * direct ClassLoader access is not affected by this annotation (including the use of
 * {@link Resources}).
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
@Inherited
@Target({ ElementType.TYPE, ElementType.METHOD })
@Retention(RetentionPolicy.RUNTIME)
@TestResourceStrategy(TestResourcesTestResourceLocator.class)
public @interface TestResources {

    /**
     * The exact names of the test resources to be included. Names are permitted to end with '*' to
     * indicate a prefix match.
     *
     * @return The names of the test resources to be included.
     */
    String[] value();
}
