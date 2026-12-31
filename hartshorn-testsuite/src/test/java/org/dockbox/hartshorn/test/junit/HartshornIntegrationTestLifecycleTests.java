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

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.dockbox.hartshorn.inject.annotations.Component;
import org.dockbox.hartshorn.inject.annotations.Inject;
import org.dockbox.hartshorn.inject.provider.LifecycleType;
import org.dockbox.hartshorn.launchpad.ApplicationContext;
import org.dockbox.hartshorn.test.annotations.TestComponents;
import org.dockbox.hartshorn.util.ApplicationRuntimeException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.extension.TestExecutionExceptionHandler;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Execution(ExecutionMode.SAME_THREAD)
public class HartshornIntegrationTestLifecycleTests {

    private final List<ApplicationContext> applications = new ArrayList<>();
    private final List<ApplicationContext> cleaned = new ArrayList<>();

    private void trackCleanup(ExtensionContext context) {
        var application = (ApplicationContext) HartshornJUnitNamespace.application(context);
        assertThat(this.applications).as("Independent lifecycles").doesNotContain(application);
        this.applications.add(application);
        HartshornJUnitNamespace.registerCleanupCallback(_ -> this.cleaned.add(application), context);
    }

    // The nested classes' stores have closed by the time the enclosing class finishes.
    @AfterAll
    void eachApplicationWasCleanedOnceAndClosed() {
        assertThat(this.applications).isNotEmpty().allMatch(ApplicationContext::isClosed);
        assertThat(this.cleaned)
                .as("One cleanup per application")
                .containsExactlyInAnyOrderElementsOf(this.applications);
    }

    @Component(lifecycle = LifecycleType.SINGLETON)
    public static class State {
        boolean touched;
    }

    @Nested
    @TestInstance(TestInstance.Lifecycle.PER_METHOD)
    @HartshornIntegrationTest(mainClass = HartshornIntegrationTestLifecycleTests.class, includeBasePackages = false)
    @TestComponents(State.class)
    class PerMethod {

        @RegisterExtension
        final BeforeEachCallback track = HartshornIntegrationTestLifecycleTests.this::trackCleanup;

        @RepeatedTest(2)
        void eachInvocationHasFreshState(@Inject State state) {
            assertThat(state.touched).isFalse();
            state.touched = true;
        }

        @RegisterExtension
        final TestExecutionExceptionHandler expectedFailure = (_, failure) -> {
            if (!(failure instanceof ExpectedFailure)) {
                throw failure;
            }
        };

        @Test
        void cleanupStillRunsWhenTheTestThrows() {
            throw new ExpectedFailure();
        }
    }

    private static class ExpectedFailure extends ApplicationRuntimeException {
        public ExpectedFailure() {
            super("Expected failure");
        }
    }

    @Nested
    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    @HartshornIntegrationTest(mainClass = HartshornIntegrationTestLifecycleTests.class, includeBasePackages = false)
    class PerClass {

        @RegisterExtension
        final BeforeAllCallback track = HartshornIntegrationTestLifecycleTests.this::trackCleanup;

        @Inject
        ApplicationContext application;

        ApplicationContext initial;

        @BeforeAll
        void rememberApplication() {
            assertThat(this.application.isClosed()).isFalse();
            this.initial = this.application;
        }

        @RepeatedTest(2)
        void usesClassApplication(@Inject ApplicationContext current) {
            assertThat(this.application).isSameAs(current);
            assertThat(current).isSameAs(this.initial);
            assertThat(current.isClosed()).isFalse();
        }

        @AfterAll
        void applicationRemainsAvailable() {
            assertThat(this.initial.isClosed()).isFalse();
        }
    }
}
