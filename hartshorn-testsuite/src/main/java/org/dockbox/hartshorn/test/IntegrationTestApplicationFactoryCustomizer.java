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

import java.lang.annotation.Annotation;
import java.lang.reflect.AnnotatedElement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.dockbox.hartshorn.inject.ComponentKey;
import org.dockbox.hartshorn.inject.ComponentKeyResolver;
import org.dockbox.hartshorn.inject.ImmutableInjectorConfiguration;
import org.dockbox.hartshorn.inject.ObjectFactory;
import org.dockbox.hartshorn.inject.ReflectionObjectFactory;
import org.dockbox.hartshorn.inject.binding.Binder;
import org.dockbox.hartshorn.inject.provider.HierarchicalComponentProviderOrchestrator;
import org.dockbox.hartshorn.inject.provider.LifecycleType;
import org.dockbox.hartshorn.inject.provider.strategy.InstantiationStrategyComponentProviderStrategy;
import org.dockbox.hartshorn.inject.provider.strategy.SingletonCacheComponentProviderStrategy;
import org.dockbox.hartshorn.inject.provider.strategy.UnboundPrototypeComponentProviderStrategy;
import org.dockbox.hartshorn.inject.targets.MethodsAndFieldsInjectionPointResolver;
import org.dockbox.hartshorn.launchpad.ApplicationContext;
import org.dockbox.hartshorn.launchpad.SimpleApplicationContext;
import org.dockbox.hartshorn.launchpad.activation.ModuleActivator;
import org.dockbox.hartshorn.launchpad.environment.ClassLoaderClasspathResourceLocator;
import org.dockbox.hartshorn.launchpad.environment.ConfigurableApplicationEnvironment;
import org.dockbox.hartshorn.launchpad.launch.StandardApplicationContextFactory;
import org.dockbox.hartshorn.launchpad.properties.EnvironmentProfilesPropertyRegistryFactory;
import org.dockbox.hartshorn.launchpad.test.ApplicationTestManager;
import org.dockbox.hartshorn.profiles.support.CompositeProfileNameResolver;
import org.dockbox.hartshorn.profiles.support.FromPropertyProfileNameResolver;
import org.dockbox.hartshorn.test.annotations.TestComponents;
import org.dockbox.hartshorn.test.annotations.TestResourceStrategy;
import org.dockbox.hartshorn.test.junit.HartshornIntegrationTest;
import org.dockbox.hartshorn.test.mocking.MockComponent;
import org.dockbox.hartshorn.test.mocking.MockComponentContext;
import org.dockbox.hartshorn.test.mocking.MockComponentProviderStrategy;
import org.dockbox.hartshorn.test.mocking.SpyComponent;
import org.dockbox.hartshorn.test.mocking.UseMocking;
import org.dockbox.hartshorn.util.configure.ContextualInitializer;
import org.dockbox.hartshorn.util.configure.Customizer;
import org.dockbox.hartshorn.util.introspect.TypeFieldsIntrospector;
import org.dockbox.hartshorn.util.introspect.view.FieldView;
import org.dockbox.hartshorn.util.introspect.view.TypeView;
import org.dockbox.hartshorn.util.types.TypeUtils;
import org.jspecify.annotations.Nullable;

/**
 * Customizer for the {@link StandardApplicationContextFactory} that configures the application
 * context for integration tests.
 *
 * @param context the integration test context describing the test setup
 *
 * @since 0.7.0
 *
 * @author Guus Lieben
 */
public record IntegrationTestApplicationFactoryCustomizer(IntegrationTestContext<?> context)
        implements Customizer<StandardApplicationContextFactory.Configurer> {

    /**
     * Integration test context containing information about the test setup.
     *
     * @param testClass the test class being executed
     * @param testInstance the instance of the test class being executed
     * @param testComponentSources all annotated elements that serve as potential configuration sources
     * @param applicationCustomizer the customizer for the test application
     * @param integrationTestDecorator the decorator for the integration test
     * @param <T> the type of the test class being executed
     *
     * @since 0.8.0
     *
     * @author Guus Lieben
     */
    public record IntegrationTestContext<T>(
            Class<T> testClass,
            @Nullable T testInstance,
            List<AnnotatedElement> testComponentSources,
            TestApplicationCustomizer applicationCustomizer,
            HartshornIntegrationTest integrationTestDecorator) {}

    private static final ObjectFactory OBJECT_FACTORY = new ReflectionObjectFactory();

    @Override
    public void configure(StandardApplicationContextFactory.Configurer constructor) {
        this.configure(
                constructor,
                new IntegrationTestConfiguration(List.of(this.context().integrationTestDecorator())));
    }

    void configure(
            StandardApplicationContextFactory.Configurer constructor, IntegrationTestConfiguration configuration) {
        constructor.environment(ConfigurableApplicationEnvironment.create(environment -> {
            environment.injectorConfiguration(ImmutableInjectorConfiguration.create(injector -> {
                injector.disableBanner();
                injector.enableBatchMode();
                injector.showStacktraces();
                this.context().applicationCustomizer().customizeInjector(injector);
            }));

            environment.applicationFSProvider(new TemporaryFileSystemProvider());
            environment.applicationContext(SimpleApplicationContext.create(application -> {
                application.defaultBindings(this::configureDefaultBindings);
                if (this.context().integrationTestDecorator().enableMocking()) {
                    application.componentProvider(HierarchicalComponentProviderOrchestrator.create(orchestrator -> {
                        orchestrator.componentProviderStrategies(strategies -> {
                            strategies
                                    .register(MockComponentProviderStrategy.class)
                                    .afterIfPresent(SingletonCacheComponentProviderStrategy.class)
                                    .beforeIfPresent(InstantiationStrategyComponentProviderStrategy.class)
                                    .beforeIfPresent(UnboundPrototypeComponentProviderStrategy.class)
                                    .add(new MockComponentProviderStrategy());
                        });
                    }));
                    application.beforeReleaseCustomizer(this::configureMockComponents);
                }
                this.context().applicationCustomizer().customizeApplication(application);
            }));

            if (this.context().integrationTestDecorator().enableMocking()) {
                environment.injectionPointsResolver(ContextualInitializer.defer(
                        () -> MethodsAndFieldsInjectionPointResolver.create(resolver -> {
                            resolver.annotations(MockComponent.class, SpyComponent.class);
                        })));
            }

            environment.propertyRegistryFactory(EnvironmentProfilesPropertyRegistryFactory.create(
                    propertyRegistryFactory -> {
                        propertyRegistryFactory.profileNameResolver(new CompositeProfileNameResolver(
                                new FromPropertyProfileNameResolver(),
                                new FromTestAnnotationProfileNameResolver(
                                        this.context().testComponentSources())));
                    }));

            registerTestResources(environment);

            this.context().applicationCustomizer().customizeEnvironment(environment);
        }));

        constructor.includePackages(
                config -> config.addAll(configuration.combined(HartshornIntegrationTest::includePackages)));
        constructor.excludePackages(
                config -> config.addAll(configuration.combined(HartshornIntegrationTest::excludePackages)));
        constructor.includeBasePackages(
                this.context().integrationTestDecorator().includeBasePackages());

        this.registerProcessors(constructor, configuration);
        for (AnnotatedElement element : this.context().testComponentSources()) {
            registerStandaloneComponents(constructor, element);
        }

        this.customizeModuleActivators(constructor);
    }

    private void configureDefaultBindings(ApplicationContext applicationContext, Binder binder) {
        binder.bind(ApplicationTestManager.class).lazySingleton(ApplicationTestManager.class);
    }

    private void configureMockComponents(ApplicationContext applicationContext) {
        TypeView<?> testType = applicationContext
                .environment()
                .introspector()
                .introspect(this.context().testClass());
        TypeFieldsIntrospector<?> fields = testType.fields();

        ComponentKeyResolver resolver = applicationContext.environment().componentKeyResolver();
        for (FieldView<?, ?> field : fields.annotatedWith(MockComponent.class)) {
            LifecycleType lifecycleType = field.annotations()
                    .get(MockComponent.class)
                    .map(MockComponent::value)
                    .orElse(LifecycleType.SINGLETON);
            this.configureMockComponent(
                    resolver, field, applicationContext, MockComponentContext.MockType.MOCK, lifecycleType);
        }
        for (FieldView<?, ?> field : fields.annotatedWith(SpyComponent.class)) {
            this.configureMockComponent(
                    resolver,
                    field,
                    applicationContext,
                    MockComponentContext.MockType.SPY,
                    // Spies always wrap whichever container is created, whether it's a singleton or
                    // prototype. So effectively the spy is a prototype.
                    LifecycleType.PROTOTYPE);
        }
    }

    private <T> void configureMockComponent(
            ComponentKeyResolver resolver,
            FieldView<?, T> field,
            ApplicationContext applicationContext,
            MockComponentContext.MockType mockType,
            LifecycleType lifecycleType) {
        ComponentKey<T> componentKey = resolver.resolve(field);
        int priority = applicationContext.environment().priorityResolver().resolve(field);
        applicationContext.firstContext(MockComponentContext.CONTEXT_KEY).peek(context -> {
            context.addMock(new MockComponentContext.ComponentDefinition<>(
                    componentKey, priority, field, mockType, lifecycleType));
        });
    }

    private void customizeModuleActivators(StandardApplicationContextFactory.Configurer constructor) {
        Class<?> next = this.context().testClass();
        Set<Annotation> moduleActivators = new HashSet<>();
        while (next != null) {
            Arrays.stream(next.getAnnotations())
                    .filter(annotation -> annotation.annotationType().isAnnotationPresent(ModuleActivator.class))
                    .forEach(moduleActivators::add);

            next = next.getSuperclass();
        }
        constructor.moduleActivators(activators -> {
            activators.addAll(moduleActivators);
            if (this.context().integrationTestDecorator().enableMocking()) {
                activators.add(TypeUtils.annotation(UseMocking.class));
            }
        });
    }

    private void registerProcessors(
            StandardApplicationContextFactory.Configurer constructor, IntegrationTestConfiguration configuration) {
        constructor.componentPreProcessors(config -> config.addAll(
                this.instantiateAll(configuration.combined(HartshornIntegrationTest::componentPreProcessors))));
        constructor.componentPostProcessors(config -> config.addAll(
                this.instantiateAll(configuration.combined(HartshornIntegrationTest::componentPostProcessors))));
        constructor.binderPostProcessors(config -> config.addAll(
                this.instantiateAll(configuration.combined(HartshornIntegrationTest::binderPostProcessors))));
    }

    private void registerTestResources(ConfigurableApplicationEnvironment.Configurer environment) {
        Set<String> includedResources = this.context().testComponentSources().stream()
                .flatMap(source -> Arrays.stream(source.getAnnotations()))
                .map(Annotation::annotationType)
                .distinct()
                .filter(annotation -> annotation.isAnnotationPresent(TestResourceStrategy.class))
                .map(annotation -> annotation.getAnnotation(TestResourceStrategy.class))
                .flatMap(strategy -> Arrays.stream(strategy.value()))
                .map(OBJECT_FACTORY::create)
                .flatMap(locator -> this.context().testComponentSources().stream()
                        .flatMap(source -> locator.locateTestResources(source).stream()))
                .collect(Collectors.toUnmodifiableSet());

        // If nothing was provided, everything is excluded by default to prevent
        // false-positive inclusion.
        environment.classpathResourceLocator(env -> new FilteredClasspathResourceLocator(
                includedResources, new ClassLoaderClasspathResourceLocator(env.input())));
    }

    private static void registerStandaloneComponents(
            StandardApplicationContextFactory.Configurer constructor, AnnotatedElement element) {
        if (element.isAnnotationPresent(TestComponents.class)) {
            TestComponents testComponents = element.getAnnotation(TestComponents.class);
            constructor.standaloneComponents(components -> components.addAll(testComponents.value()));
        }
    }

    private <T> List<T> instantiateAll(List<Class<? extends T>> types) {
        List<T> result = new ArrayList<>();
        for (Class<? extends T> type : types) {
            result.add(OBJECT_FACTORY.create(type));
        }
        return result;
    }
}
