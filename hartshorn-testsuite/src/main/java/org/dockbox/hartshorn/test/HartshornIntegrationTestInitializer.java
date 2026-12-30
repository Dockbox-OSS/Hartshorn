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
import org.dockbox.hartshorn.test.junit.HartshornIntegrationTest;
import org.dockbox.hartshorn.test.junit.HartshornJUnitIntegrationTestBootstrapCallback;
import org.dockbox.hartshorn.util.configure.Customizer;
import org.dockbox.hartshorn.util.option.Option;
import org.jspecify.annotations.NonNull;

import java.lang.reflect.AnnotatedElement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.SequencedCollection;
import java.util.stream.Collectors;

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

        TestApplicationCustomizer customizer = this.resolveCustomizer(elements);
        ApplicationBuilder<?> applicationBuilder = this.prepareFactory(testClass, testInstance, elements, customizer);
        ApplicationContext applicationContext = applicationBuilder.create();

        if (applicationContext == null) {
            throw new IllegalStateException("Could not create application context");
        }

        if (testInstance != null) {
            this.populateTestInstance(testInstance, applicationContext);
        }
        return applicationContext;
    }

    private TestApplicationCustomizer resolveCustomizer(List<AnnotatedElement> elements) {
        List<TestApplicationCustomizer> customizers = elements.stream()
                .filter(element -> element.isAnnotationPresent(HartshornIntegrationTest.class))
                .map(element -> element.getAnnotation(HartshornIntegrationTest.class))
                .flatMap(integrationTest -> Arrays.stream(integrationTest.customizers()))
                .map(OBJECT_FACTORY::create)
                .collect(Collectors.toList());
        return new CompositeTestApplicationCustomizer(customizers);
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
            TestApplicationCustomizer applicationCustomizer) {
        return StandardApplicationBuilder.create(builder -> {
            customizeBuilderWithTestSources(testClass, testComponentSources, builder);

            var context = new IntegrationTestApplicationFactoryCustomizer.IntegrationTestContext<>(
                    testClass,
                    testInstance,
                    testComponentSources,
                    applicationCustomizer,
                    testClass.getAnnotation(HartshornIntegrationTest.class)
            );
            var customizer = new IntegrationTestApplicationFactoryCustomizer(context);
            builder.applicationContextFactory(StandardApplicationContextFactory.create(factory -> {
                customizer.configure(factory);
                applicationCustomizer.customizeFactory(factory);
            }));

            applicationCustomizer.customizeBuilder(builder);
        });
    }

    private void customizeBuilderWithTestSources(
            Class<?> testClass,
            SequencedCollection<AnnotatedElement> testComponentSources,
            StandardApplicationBuilder.Configurer builder) {
        // Note: initial default, may be overwritten by either the test decorator, or test
        // customizers
        builder.mainClass(testClass);

        for (AnnotatedElement element : testComponentSources) {
            Option.of(element.getAnnotation(HartshornIntegrationTest.class))
                    .map(HartshornIntegrationTest::mainClass)
                    .filter(mainClass -> mainClass != Void.class)
                    .peek(builder::mainClass);

            Option.of(element.getAnnotation(TestProperties.class))
                    .map(TestProperties::value)
                    .peek(properties -> builder.arguments(args -> args.addAll(properties)));
        }
    }
}
