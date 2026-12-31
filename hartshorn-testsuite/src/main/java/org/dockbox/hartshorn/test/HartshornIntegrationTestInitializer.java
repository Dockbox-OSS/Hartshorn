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

import java.lang.reflect.AnnotatedElement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.dockbox.hartshorn.context.SimpleSingleElementContext;
import org.dockbox.hartshorn.inject.ObjectFactory;
import org.dockbox.hartshorn.inject.ReflectionObjectFactory;
import org.dockbox.hartshorn.inject.populate.ComponentPopulator;
import org.dockbox.hartshorn.inject.populate.StrategyComponentPopulator;
import org.dockbox.hartshorn.launchpad.ApplicationContext;
import org.dockbox.hartshorn.launchpad.launch.ApplicationBuilder;
import org.dockbox.hartshorn.launchpad.launch.StandardApplicationBuilder;
import org.dockbox.hartshorn.launchpad.launch.StandardApplicationContextFactory;
import org.dockbox.hartshorn.test.annotations.TestProperties;
import org.dockbox.hartshorn.test.junit.HartshornJUnitIntegrationTestBootstrapCallback;
import org.dockbox.hartshorn.util.configure.Customizer;
import org.dockbox.hartshorn.util.option.Option;
import org.jspecify.annotations.NonNull;

/**
 * Initializes the test environment for integration tests. This class is responsible for invoking
 * any custom test environment modifiers, preparing the application factory and creating the
 * application context, and performing additional injection on the test instance if necessary.
 *
 * @see HartshornJUnitIntegrationTestBootstrapCallback
 *
 * @since 0.7.0
 *
 * @author Guus Lieben
 */
public class HartshornIntegrationTestInitializer {

    private static final ObjectFactory OBJECT_FACTORY = new ReflectionObjectFactory();

    /**
     * Creates a new application context for the given test class, test instance and component
     * sources.
     *
     * @param testClass the test class
     * @param testInstance the test instance, may be {@code null} for class lifecycle tests
     * @param testComponentSources the component sources to use for the test
     *
     * @return the created application context
     */
    @NonNull
    public <T> ApplicationContext createTestApplicationContext(
            Class<T> testClass, T testInstance, AnnotatedElement[] testComponentSources) {
        if (testClass == null) {
            throw new IllegalArgumentException("Test class cannot be null");
        }

        List<AnnotatedElement> elements = Arrays.stream(testComponentSources)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(ArrayList::new));
        elements.add(testClass);

        IntegrationTestConfiguration configuration = IntegrationTestConfiguration.resolve(elements);
        ApplicationBuilder<?> applicationBuilder = this.prepareFactory(testClass, testInstance, elements, configuration);
        ApplicationContext applicationContext = applicationBuilder.create();

        if (applicationContext == null) {
            throw new IllegalStateException("Could not create application context");
        }

        if (testInstance != null) {
            this.populateTestInstance(testInstance, applicationContext);
        }
        return applicationContext;
    }

    /**
     * Populates the given test instance with dependencies resolved from the provided application
     * context.
     *
     * @param instance the test instance to populate
     * @param applicationContext the application context to use for population
     */
    protected void populateTestInstance(Object instance, ApplicationContext applicationContext) {
        SimpleSingleElementContext<ApplicationContext> elementContext =
                SimpleSingleElementContext.create(applicationContext);
        ComponentPopulator populator =
                StrategyComponentPopulator.create(Customizer.useDefaults()).initialize(elementContext);
        populator.populate(instance, applicationContext.scope());
    }

    private <T> ApplicationBuilder<?> prepareFactory(
            Class<T> testClass,
            T testInstance,
            List<AnnotatedElement> testComponentSources,
            IntegrationTestConfiguration configuration) {
        var applicationCustomizer = new CompositeTestApplicationCustomizer(configuration.declarations().stream()
                .flatMap(declaration -> Arrays.stream(declaration.customizers()))
                .map(OBJECT_FACTORY::create)
                .collect(Collectors.toList()));
        return StandardApplicationBuilder.create(builder -> {
            builder.mainClass(configuration.mainClass(testClass));
            for (AnnotatedElement element : testComponentSources) {
                Option.of(element.getAnnotation(TestProperties.class))
                        .map(TestProperties::value)
                        .peek(properties -> builder.arguments(args -> args.addAll(properties)));
            }

            var context = new IntegrationTestApplicationFactoryCustomizer.IntegrationTestContext<>(
                    testClass,
                    testInstance,
                    testComponentSources,
                    applicationCustomizer,
                    configuration.settings());
            var customizer = new IntegrationTestApplicationFactoryCustomizer(context);
            builder.applicationContextFactory(StandardApplicationContextFactory.create(factory -> {
                customizer.configure(factory, configuration);
                applicationCustomizer.customizeFactory(factory);
            }));

            applicationCustomizer.customizeBuilder(builder);
        });
    }
}
