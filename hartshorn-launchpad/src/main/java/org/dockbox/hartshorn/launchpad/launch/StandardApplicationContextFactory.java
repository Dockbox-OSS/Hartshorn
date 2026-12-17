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

package org.dockbox.hartshorn.launchpad.launch;

import org.dockbox.hartshorn.context.SingleElementContext;
import org.dockbox.hartshorn.inject.binding.DefaultBindingConfigurer;
import org.dockbox.hartshorn.inject.binding.DefaultBindingConfigurerContext;
import org.dockbox.hartshorn.inject.condition.Condition;
import org.dockbox.hartshorn.inject.processing.*;
import org.dockbox.hartshorn.inject.provider.ComponentProviderOrchestrator;
import org.dockbox.hartshorn.inject.provider.PostProcessingComponentProvider;
import org.dockbox.hartshorn.inject.scope.ScopeKey;
import org.dockbox.hartshorn.launchpad.ApplicationContext;
import org.dockbox.hartshorn.launchpad.ProcessableApplicationContext;
import org.dockbox.hartshorn.launchpad.activation.ModuleActivator;
import org.dockbox.hartshorn.launchpad.activation.ModuleActivatorCollector;
import org.dockbox.hartshorn.launchpad.activation.ModuleActivatorContext;
import org.dockbox.hartshorn.launchpad.annotations.UseLaunchpad;
import org.dockbox.hartshorn.launchpad.annotations.UseLifecycleObservers;
import org.dockbox.hartshorn.launchpad.annotations.UseProxying;
import org.dockbox.hartshorn.launchpad.configuration.BindingConfigurerBinderPostProcessorAdapter;
import org.dockbox.hartshorn.launchpad.configuration.ScopeFilteredDelegateBinderPostProcessor;
import org.dockbox.hartshorn.launchpad.environment.ApplicationEnvironment;
import org.dockbox.hartshorn.launchpad.environment.ConfigurableApplicationEnvironment;
import org.dockbox.hartshorn.launchpad.lifecycle.LifecycleObserver;
import org.dockbox.hartshorn.launchpad.lifecycle.ObservableApplicationEnvironment;
import org.dockbox.hartshorn.util.collections.CollectionUtilities;
import org.dockbox.hartshorn.util.configure.ContextualInitializer;
import org.dockbox.hartshorn.util.configure.Customizer;
import org.dockbox.hartshorn.util.configure.LazyStreamableConfigurer;
import org.dockbox.hartshorn.util.configure.StreamableConfigurer;
import org.dockbox.hartshorn.util.introspect.scan.PredefinedSetTypeReferenceCollector;
import org.dockbox.hartshorn.util.introspect.scan.TypeReferenceCollectorContext;
import org.dockbox.hartshorn.util.introspect.scan.classpath.ClassPathScannerTypeReferenceCollector;
import org.dockbox.hartshorn.util.types.TypeUtils;

import java.lang.annotation.Annotation;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * The standard implementation of an {@link ApplicationContextFactory}. This factory is responsible
 * for creating an application context based on the configuration that is provided by the
 * application build context. The factory is configured by a {@link Configurer} instance, which
 * allows for customization of the application context creation process, without needing to subclass
 * this factory.
 *
 * @since 0.4.11
 *
 * @author Guus Lieben
 */
public class StandardApplicationContextFactory implements ApplicationContextFactory {

    private final SingleElementContext<? extends ApplicationBuildContext> initializerContext;
    private final ApplicationBuildContext buildContext;
    private final Configurer configurer;

    private ComponentProcessorRegistrar componentProcessorRegistrar;
    private ModuleActivatorCollector activatorCollector;

    private StandardApplicationContextFactory(
            SingleElementContext<? extends ApplicationBuildContext> initializerContext, Configurer configurer) {
        this.initializerContext = initializerContext;
        this.buildContext = initializerContext.input();
        this.configurer = configurer;
    }

    @Override
    public ApplicationContext createContext() {
        ApplicationBootstrapContext bootstrapContext = new ApplicationBootstrapContext(
                this.buildContext.mainClass(),
                this.buildContext.arguments(),
                this.buildContext.logger(),
                this.configurer.includeBasePackages.initialize(this.initializerContext),
                this.configurer.includeEnvironmentTypeResources.initialize(this.initializerContext),
                this.buildContext.applicationName());

        SingleElementContext<ApplicationBootstrapContext> bootstrapInitializerContext =
                this.initializerContext.transform(bootstrapContext);

        this.activatorCollector = new ModuleActivatorCollector();
        Set<Annotation> activators = this.moduleActivators(bootstrapContext);
        ModuleActivatorContext moduleActivatorContext = new ModuleActivatorContext(activators);
        bootstrapContext.addContext(moduleActivatorContext);
        bootstrapInitializerContext.addContext(moduleActivatorContext);

        TypeReferenceCollectorContext collectorContext = new TypeReferenceCollectorContext();
        this.enhanceTypeReferenceCollectorContext(bootstrapContext, collectorContext, activators);
        bootstrapContext.addContext(collectorContext);
        bootstrapInitializerContext.addContext(collectorContext);

        ApplicationEnvironment environment = this.configurer.environment.initialize(bootstrapInitializerContext);
        ApplicationContext applicationContext = environment.applicationContext();
        applicationContext.addContext(moduleActivatorContext);
        applicationContext.addContext(collectorContext);
        applicationContext.addContext(bootstrapContext);

        this.componentProcessorRegistrar = new ComponentProcessorRegistrar(this.buildContext);

        this.configure(applicationContext, bootstrapInitializerContext);
        if (applicationContext instanceof ProcessableApplicationContext activatingApplicationContext) {
            activatingApplicationContext.loadContext();
        }
        this.finalizeContext(applicationContext);

        // Any relevant contexts should've been copied to the application at this point, anything
        // else should be expired before releasing.
        applicationContext.expireContext(bootstrapContext);

        return applicationContext;
    }

    /**
     * Configures the application context with all necessary components. This includes module
     * activators, type reference collectors, and component processors.
     *
     * @param applicationContext The application context to configure
     * @param bootstrapContext The bootstrap context that is used to create the application context
     */
    private void configure(
            ApplicationContext applicationContext, SingleElementContext<ApplicationBootstrapContext> bootstrapContext) {
        bootstrapContext.input().firstContext(ModuleActivatorContext.class).peek(activatorContext -> {
            this.registerComponentProcessors(
                    activatorContext.activators(), bootstrapContext.transform(applicationContext));
        });
    }

    /**
     * Registers all component processors that are present in the application configuration. This
     * includes processors that are configured by the application itself, and processors that are
     * present on the main class of the application.
     *
     * @param context The initializer context containing the application context to register the
     * processors to
     * @param activators The set of module activators that are present in the application
     * configuration
     */
    private void registerComponentProcessors(
            Set<Annotation> activators, SingleElementContext<ApplicationContext> context) {
        ApplicationContext applicationContext = context.input();
        // checkstyle:off LineLength
        this.componentProcessorRegistrar.withAdditionalComponentProcessors(
                this.configurer.componentPreProcessors.initialize(context));
        this.componentProcessorRegistrar.withAdditionalComponentProcessors(
                this.configurer.componentPostProcessors.initialize(context));
        this.componentProcessorRegistrar.withAdditionalBinderProcessors(
                this.configurer.binderPostProcessors.initialize(context));
        // checkstyle:on LineLength

        Set<ModuleActivator> moduleActivators = activators.stream()
                .flatMap(activator -> this.activatorCollector.collectDeclarationsOnActivator(activator).stream())
                .collect(Collectors.toSet());

        if (applicationContext.defaultProvider()
                instanceof PostProcessingComponentProvider processingComponentProvider) {
            ComponentProcessorRegistry registry = processingComponentProvider.processorRegistry();
            this.componentProcessorRegistrar.registerComponentProcessors(
                    registry, applicationContext.environment().introspector(), moduleActivators);
        } else {
            this.buildContext
                    .logger()
                    .warn("Default component provider is not processable, "
                            + "component processors will not be registered");
        }

        if (applicationContext.defaultProvider() instanceof ComponentProviderOrchestrator orchestrator) {
            if (orchestrator.containsScope(applicationContext.scope())) {
                throw new IllegalStateException(
                        "Application context scope is already present in the component provider "
                                + "orchestrator, cannot process after release");
            }
            HierarchicalBinderProcessorRegistry registry = orchestrator.binderProcessorRegistry();
            this.componentProcessorRegistrar.registerBinderProcessors(
                    registry, applicationContext.environment().introspector(), moduleActivators);

            DefaultBindingConfigurer configurer = DefaultBindingConfigurer.empty();
            for (DefaultBindingConfigurerContext configurerContext :
                    this.initializerContext.contexts(DefaultBindingConfigurerContext.class)) {
                configurer = configurer.compose(configurerContext.configurer());
            }
            HierarchicalBinderPostProcessor processor = new BindingConfigurerBinderPostProcessorAdapter(configurer);
            ScopeKey scopeKey = applicationContext.scope().installableScopeType();
            // Only apply to global scope to prevent duplicating bindings across inheriting scopes
            registry.register(ScopeFilteredDelegateBinderPostProcessor.create(processor, scopeKey));
        } else {
            this.buildContext
                    .logger()
                    .warn("Default component provider is not orchestrating binders, "
                            + "binder processors will not be registered");
        }
    }

    /**
     * Collects all module activators that are present in the application configuration. This
     * includes activators that are configured by the application itself, and activators that are
     * present on the main class of the application.
     *
     * @param bootstrapContext The bootstrap context that is used to create the application context
     *
     * @return The set of module activators that are present in the application configuration
     */
    private Set<Annotation> moduleActivators(ApplicationBootstrapContext bootstrapContext) {
        SingleElementContext<ApplicationBootstrapContext> bootstrap =
                this.initializerContext.transform(bootstrapContext);
        List<Annotation> configuredActivators = this.configurer.moduleActivators.initialize(bootstrap).stream()
                .flatMap(activator -> this.activatorCollector.collectModuleActivatorsRecursively(activator).stream())
                .toList();
        Set<Annotation> additionalActivators = this.activatorCollector.moduleActivators(bootstrapContext.mainClass());
        return CollectionUtilities.merge(configuredActivators, additionalActivators);
    }

    /**
     * Enhances the type reference collector context with any collectors that can be derived from
     * the application bootstrap context and the application environment. By default, this includes
     * collectors for all packages that are scanned by the application, and a collector for all
     * standalone components that are present in the configuration.
     *
     * @param bootstrapContext The bootstrap context that is used to create the application context
     * @param collectorContext The collector context to enhance
     * @param activators The activators that are present on the main class
     */
    private void enhanceTypeReferenceCollectorContext(
            ApplicationBootstrapContext bootstrapContext,
            TypeReferenceCollectorContext collectorContext,
            Set<Annotation> activators) {
        Set<String> includePackages = this.collectPrefixesForRegistering(bootstrapContext, activators).stream()
                .filter(Predicate.not(String::isEmpty))
                .collect(Collectors.toSet());

        Set<String> excludePackages = Set.copyOf(
                this.configurer.excludePackages.initialize(this.initializerContext.transform(bootstrapContext)));

        if (!includePackages.isEmpty()) {
            ClassPathScannerTypeReferenceCollector collector =
                    new ClassPathScannerTypeReferenceCollector(includePackages);
            collector.excludePackages(excludePackages);
            collectorContext.register(collector);
        }

        Set<Class<?>> standaloneComponents = Set.copyOf(
                this.configurer.standaloneComponents.initialize(this.initializerContext.transform(bootstrapContext)));
        if (!standaloneComponents.isEmpty()) {
            collectorContext.register(PredefinedSetTypeReferenceCollector.of(standaloneComponents));
        }
        if (bootstrapContext.includeEnvironmentTypeResources()) {
            collectorContext.register(new ResourceConfigurationTypeReferenceCollector());
        }
    }

    /**
     * Collects the prefixes that should be used to register components in the application context.
     * This collects prefixes from the main class, and from any module activators that are present
     * in the configuration.
     *
     * @param bootstrapContext The bootstrap context that is used to create the application context
     * @param activators The activators that are present on the main class
     *
     * @return The prefixes that should be used to register components in the application context
     */
    protected Set<String> collectPrefixesForRegistering(
            ApplicationBootstrapContext bootstrapContext, Set<Annotation> activators) {
        Set<String> prefixes = new HashSet<>(
                this.configurer.includePackages.initialize(this.initializerContext.transform(bootstrapContext)));

        // Application may prefer to use alternative packages for scanning. This is configured by
        // the application bootstrap context.
        if (bootstrapContext.includeBasePackages()) {
            if (bootstrapContext.mainClass().getPackageName().isEmpty()) {
                this.buildContext
                        .logger()
                        .warn("Base package scanning is active, but main class is in unnamed package. "
                                + "Will not include base package of main class during classpath scan. "
                                + "This may lead to components not being registered if no other packages "
                                + "are included explicitly.");
            } else {
                prefixes.add(bootstrapContext.mainClass().getPackageName());
            }
        }

        for (Annotation moduleActivator : activators) {
            if (!moduleActivator.annotationType().isAnnotationPresent(ModuleActivator.class)) {
                throw new IllegalStateException("Module activator annotation "
                        + moduleActivator
                        + " is not annotated with @"
                        + ModuleActivator.class.getSimpleName());
            }

            ModuleActivator activator = moduleActivator.annotationType().getAnnotation(ModuleActivator.class);
            prefixes.addAll(List.of(activator.scanPackages()));
        }

        return prefixes;
    }

    /**
     * Finalizes the application context before releasing it to the application. This method is
     * called after the application context itself is ready for use, but any components that are
     * managed by the application context have not yet been activated and/or notified of the
     * application context creation.
     *
     * @param applicationContext The application context that has been created
     */
    private void finalizeContext(ApplicationContext applicationContext) {
        this.buildContext.logger().debug("Finalizing application context before releasing to application");
        this.notifyObservers(applicationContext);
    }

    /**
     * Notifies all observers of the application environment that the application context has been
     * created. This method is called after all components have been registered and processed, but
     * before they are activated and shutdown hooks are registered.
     *
     * @param applicationContext The application context that has been created
     */
    protected void notifyObservers(ApplicationContext applicationContext) {
        if (applicationContext.environment() instanceof ObservableApplicationEnvironment observable) {
            this.buildContext
                    .logger()
                    .debug("Notifying application environment observers of application context creation");
            for (LifecycleObserver observer : observable.observers(LifecycleObserver.class)) {
                observer.onStarted(applicationContext);
            }
        }
    }

    /**
     * Creates a new {@link StandardApplicationContextFactory} instance, based on the provided
     * customizer. The result will always be a new instance of
     * {@link StandardApplicationContextFactory}, unless the returned initializer is manually
     * {@link ContextualInitializer#cached() cached}.
     *
     * @param customizer The customizer that is used to configure the application context factory
     *
     * @return A new initializer for {@link StandardApplicationContextFactory} instances
     */
    public static ContextualInitializer<ApplicationBuildContext, StandardApplicationContextFactory> create(
            Customizer<Configurer> customizer) {
        return context -> {
            Configurer configurer = new Configurer();
            customizer.configure(configurer);
            return new StandardApplicationContextFactory(context, configurer);
        };
    }

    /**
     * A configurator for the {@link StandardApplicationContextFactory}. This class is used to
     * configure the application context factory, without needing to subclass it.
     *
     * @since 0.5.0
     *
     * @author Guus Lieben
     */
    public static class Configurer {

        // checkstyle:off LineLength
        private final LazyStreamableConfigurer<ApplicationBootstrapContext, Annotation> moduleActivators =
                LazyStreamableConfigurer.of(TypeUtils.annotation(UseLaunchpad.class));

        private final LazyStreamableConfigurer<ApplicationContext, ComponentPreProcessor> componentPreProcessors =
                LazyStreamableConfigurer.empty();
        private final LazyStreamableConfigurer<ApplicationContext, HierarchicalBinderPostProcessor>
                binderPostProcessors = LazyStreamableConfigurer.empty();
        private final LazyStreamableConfigurer<ApplicationContext, ComponentPostProcessor> componentPostProcessors =
                LazyStreamableConfigurer.of(collection -> {
                    collection.add(ContextualInitializer.defer(
                            () -> ContainerAwareComponentPopulatorPostProcessor.create(Customizer.useDefaults())));
                });

        private final LazyStreamableConfigurer<ApplicationBootstrapContext, Class<?>> standaloneComponents =
                LazyStreamableConfigurer.empty();
        private final LazyStreamableConfigurer<ApplicationBootstrapContext, String> includePackages =
                LazyStreamableConfigurer.empty();
        private final LazyStreamableConfigurer<ApplicationBootstrapContext, String> excludePackages =
                LazyStreamableConfigurer.empty();

        private ContextualInitializer<ApplicationBootstrapContext, ? extends ApplicationEnvironment> environment =
                ConfigurableApplicationEnvironment.create(Customizer.useDefaults());

        private ContextualInitializer<ApplicationBuildContext, Boolean> includeBasePackages = ContextualInitializer.of(
                context -> !context.mainClass().getPackageName().isEmpty());
        private ContextualInitializer<ApplicationBuildContext, Boolean> includeEnvironmentTypeResources = ContextualInitializer.of(
                _ -> true
        );
        // checkstyle:on LineLength

        /**
         * Configures the module activators that are used to collect component processors. By
         * default, this includes the {@link UseLifecycleObservers} and {@link UseProxying}
         * annotations.
         *
         * @param customizer The customizer that is used to configure the module activators
         *
         * @return The current configurator instance
         */
        public Configurer moduleActivators(
                Customizer<StreamableConfigurer<ApplicationBootstrapContext, Annotation>> customizer) {
            this.moduleActivators.customizer(customizer);
            return this;
        }

        /**
         * Configures the binder post-processors that are used to process binders when they are
         * registered. By default, this contains no post-processors.
         *
         * @param customizer The customizer that is used to configure the binder post-processors
         *
         * @return The current configurator instance
         */
        public Configurer binderPostProcessors(
                Customizer<StreamableConfigurer<ApplicationContext, HierarchicalBinderPostProcessor>> customizer) {
            this.binderPostProcessors.customizer(customizer);
            return this;
        }

        /**
         * Configures the component pre-processors that are used to process components before they
         * are activated. By default, this contains no pre-processors.
         *
         * @param customizer The customizer that is used to configure the component pre-processors
         *
         * @return The current configurator instance
         */
        public Configurer componentPreProcessors(
                Customizer<StreamableConfigurer<ApplicationContext, ComponentPreProcessor>> customizer) {
            this.componentPreProcessors.customizer(customizer);
            return this;
        }

        /**
         * Configures the component post-processors that are used to process components after they
         * are instantiated by the container. By default, this contains a
         * {@link ComponentPopulatorPostProcessor} that is used to finalize components.
         *
         * @param customizer The customizer that is used to configure the component post-processors
         *
         * @return The current configurator instance
         */
        public Configurer componentPostProcessors(
                Customizer<StreamableConfigurer<ApplicationContext, ComponentPostProcessor>> customizer) {
            this.componentPostProcessors.customizer(customizer);
            return this;
        }

        /**
         * Configures the standalone components that should be added to the application, but are not
         * scanned by the application by default. By default, this contains no standalone
         * components.
         *
         * <p><b>Note:</b> Standalone components should typically only be needed in test
         * environments, in other cases it is
         * recommended to use {@link Condition}s to conditionally register components.
         *
         * @param customizer The customizer that is used to configure the standalone components
         *
         * @return The current configurator instance
         */
        public Configurer standaloneComponents(
                Customizer<StreamableConfigurer<ApplicationBootstrapContext, Class<?>>> customizer) {
            this.standaloneComponents.customizer(customizer);
            return this;
        }

        /**
         * Configures the packages that should be scanned by the application. By default, this
         * contains no packages outside the main class package and values provided by
         * {@link ModuleActivator#scanPackages() module activators}.
         *
         * @param customizer The customizer that is used to configure the packages that should be
         * scanned
         *
         * @return The current configurator instance
         */
        public Configurer includePackages(
                Customizer<StreamableConfigurer<ApplicationBootstrapContext, String>> customizer) {
            this.includePackages.customizer(customizer);
            return this;
        }

        /**
         * Configures the packages that should be excluded from scanning by the application. By
         * default, this contains no excluded packages.
         *
         * @param customizer The customizer that is used to configure the packages that should be
         * excluded from scanning
         *
         * @return The current configurator instance
         */
        public Configurer excludePackages(
                Customizer<StreamableConfigurer<ApplicationBootstrapContext, String>> customizer) {
            this.excludePackages.customizer(customizer);
            return this;
        }

        /**
         * Configures the environment that is used to manage the application context. By default,
         * this uses the {@link ConfigurableApplicationEnvironment} with default settings.
         *
         * @param environment The environment to use
         *
         * @return The current configurator instance
         */
        public Configurer environment(ApplicationEnvironment environment) {
            return this.environment(ContextualInitializer.of(environment));
        }

        /**
         * Configures the environment that is used to manage the application context. By default,
         * this uses the {@link ConfigurableApplicationEnvironment} with default settings.
         *
         * @param environment The environment to use
         *
         * @return The current configurator instance
         */
        public Configurer environment(
                ContextualInitializer<ApplicationBootstrapContext, ? extends ApplicationEnvironment> environment) {
            this.environment = environment;
            return this;
        }

        /**
         * Configures whether the base packages of the main class should be included in the scanning
         * process. By default, this is enabled.
         *
         * @param includeBasePackages Whether the base packages of the main class should be included
         * in the scanning process
         *
         * @return The current configurator instance
         */
        public Configurer includeBasePackages(boolean includeBasePackages) {
            return this.includeBasePackages(ContextualInitializer.of(includeBasePackages));
        }

        /**
         * Configures whether the base packages of the main class should be included in the scanning
         * process. By default, this is enabled.
         *
         * @param includeBasePackages Whether the base packages of the main class should be included
         * in the scanning process
         *
         * @return The current configurator instance
         */
        public Configurer includeBasePackages(
                ContextualInitializer<ApplicationBuildContext, Boolean> includeBasePackages) {
            this.includeBasePackages = includeBasePackages;
            return this;
        }

        /**
         * Configures whether the environment type resources ({@code hartshorn.environment.types}) should be included in
         * the scanning process. By default, this is enabled.
         *
         * @param includeResources Whether the environment type resources should be included
         * in the scanning process
         *
         * @return The current configurator instance
         */
        public Configurer includeEnvironmentTypeResources(boolean includeResources) {
            return this.includeEnvironmentTypeResources(ContextualInitializer.of(_ -> includeResources));
        }

        /**
         * Configures whether the environment type resources ({@code hartshorn.environment.types}) should be included in
         * the scanning process. By default, this is enabled.
         *
         * @param includeResources Whether the environment type resources should be included
         * in the scanning process
         *
         * @return The current configurator instance
         */
        public Configurer includeEnvironmentTypeResources(
                ContextualInitializer<ApplicationBuildContext, Boolean> includeResources) {
            this.includeEnvironmentTypeResources = includeResources;
            return this;
        }

    }
}
