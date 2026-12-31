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

package org.dockbox.hartshorn.test.junit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.dockbox.hartshorn.inject.InjectionCapableApplication;
import org.dockbox.hartshorn.inject.annotations.Inject;
import org.dockbox.hartshorn.inject.annotations.Populate;
import org.dockbox.hartshorn.inject.processing.ComponentPostProcessor;
import org.dockbox.hartshorn.inject.processing.ComponentPreProcessor;
import org.dockbox.hartshorn.inject.processing.ComponentProcessor;
import org.dockbox.hartshorn.inject.processing.HierarchicalBinderPostProcessor;
import org.dockbox.hartshorn.launchpad.ApplicationContext;
import org.dockbox.hartshorn.launchpad.activation.ModuleActivator;
import org.dockbox.hartshorn.launchpad.launch.StandardApplicationBuilder;
import org.dockbox.hartshorn.launchpad.launch.StandardApplicationContextFactory;
import org.dockbox.hartshorn.test.TestApplicationCustomizer;
import org.dockbox.hartshorn.test.annotations.TestResourceStrategy;
import org.dockbox.hartshorn.test.mocking.MockComponent;
import org.dockbox.hartshorn.test.mocking.MockProvider;
import org.dockbox.hartshorn.test.mocking.SpyComponent;
import org.dockbox.hartshorn.test.resources.TestPropertiesTestResourceLocator;
import org.dockbox.hartshorn.util.configure.Customizer;
import org.dockbox.hartshorn.util.introspect.annotations.Extends;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.Extension;

/**
 * Annotation for test classes that should be run with the Hartshorn test suite. This will
 * automatically provide the test class with Hartshorn-specific {@link Extension}s that will provide
 * an active {@link InjectionCapableApplication} for the test class. The provided
 * {@link InjectionCapableApplication} is refreshed according to the lifecycle of the test class.
 *
 * <p>Additionally, the extensions will inject fields annotated with {@link Inject} within the test
 * class.
 * Like the active {@link ApplicationContext}, this will be refreshed according to the lifecycle of
 * the test class.
 *
 * <p>For a per-method application, a method annotation supplies the boolean settings (including
 * their defaults). An explicit method main class overrides the class main class. Package and processor
 * lists are combined in class-first order, ignoring duplicates. With a per-class lifecycle,
 * specify construction settings on the class because the application starts before any method runs.
 *
 * @see HartshornInjectParameterResolver
 * @see HartshornJUnitCleanupCallback
 * @see HartshornJUnitIntegrationTestBootstrapCallback
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Inherited
@ExtendWith({
    HartshornInjectParameterResolver.class,
    HartshornJUnitCleanupCallback.class,
    HartshornJUnitIntegrationTestBootstrapCallback.class,
})
@TestResourceStrategy(TestPropertiesTestResourceLocator.class)
@Extends(Populate.class)
@Populate(Populate.Type.FIELDS)
public @interface HartshornIntegrationTest {

    /**
     * Additional {@link ComponentPreProcessor}s to use when creating the {@link ApplicationContext}
     * for the test class or method. These will be added to the default set of
     * {@link ComponentPreProcessor}s used by the test suite, even if they are not found through
     * prefix scanning.
     *
     * @return the additional {@link ComponentPreProcessor}s to use
     *
     * @see StandardApplicationContextFactory.Configurer#componentPreProcessors(Customizer)
     */
    Class<? extends ComponentPreProcessor>[] componentPreProcessors() default {};

    /**
     * Additional {@link ComponentPostProcessor}s to use when creating the
     * {@link ApplicationContext} for the test class or method. These will be added to the default
     * set of {@link ComponentPostProcessor}s used by the test suite, even if they are not found
     * through prefix scanning.
     *
     * @return the additional {@link ComponentPostProcessor}s to use
     *
     * @see StandardApplicationContextFactory.Configurer#componentPostProcessors(Customizer)
     */
    Class<? extends ComponentPostProcessor>[] componentPostProcessors() default {};

    /**
     * Additional {@link HierarchicalBinderPostProcessor}s to use when creating the
     * {@link ApplicationContext} for the test class or method. These will be added to the default
     * set of {@link HierarchicalBinderPostProcessor}s used by the test suite, even if they are not
     * found through prefix scanning.
     *
     * @return the additional {@link HierarchicalBinderPostProcessor}s to use
     *
     * @see StandardApplicationContextFactory.Configurer#binderPostProcessors(Customizer)
     */
    Class<? extends HierarchicalBinderPostProcessor>[] binderPostProcessors() default {};

    /**
     * Additional packages to scan for {@link ComponentProcessor}s when creating the
     * {@link ApplicationContext} for the test class or method. These will be added to the default
     * set of packages scanned by the test suite, even if they are not known to the chosen
     * {@link #mainClass()}.
     *
     * @return the additional packages to scan
     *
     * @see StandardApplicationContextFactory.Configurer#includePackages(Customizer)
     */
    String[] includePackages() default {};

    /**
     * Packages to exclude from scanning when creating the {@link ApplicationContext} for the test
     * class or method. These will be excluded in addition to any packages excluded by default by
     * the test suite.
     *
     * @return the packages to exclude from scanning
     *
     * @see StandardApplicationContextFactory.Configurer#excludePackages(Customizer)
     */
    String[] excludePackages() default {};

    /**
     * Whether to include the base package of the main class explicitly, or to only use the prefixes
     * provided to {@link #includePackages()}. Defaults to {@code true}.
     *
     * @return whether to include the base package of the main class
     *
     * @see StandardApplicationContextFactory.Configurer#includeBasePackages(boolean)
     */
    boolean includeBasePackages() default true;

    /**
     * Sets the main class to use. Depending on the type of application environment, this may
     * require the class to have relevant {@link ModuleActivator module activators}. Alternative
     * metadata sources may be used, depending on the application environment.
     *
     * @return the main class to use, or {@link Void} if not set
     *
     * @see StandardApplicationBuilder.Configurer#mainClass(Class)
     */
    Class<?> mainClass() default Void.class;

    /**
     * Customizers to apply to the test application upon creation. These can be used to further
     * configure the application before it is started.
     *
     * @return the customizers to apply
     */
    Class<? extends TestApplicationCustomizer>[] customizers() default {};

    /**
     * Whether to enable mocking in the test application. If enabled, mocking will be enabled
     * through {@link MockComponent} and {@link SpyComponent}. Using either annotation requires a
     * {@link MockProvider} on the test classpath, such as
     * {@code hartshorn-testsuite-mockito}.
     *
     * @return whether mocking is enabled in the test application
     */
    boolean enableMocking() default true;
}
