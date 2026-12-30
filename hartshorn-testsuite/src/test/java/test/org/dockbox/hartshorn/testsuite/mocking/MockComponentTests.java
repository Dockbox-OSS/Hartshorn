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

package test.org.dockbox.hartshorn.testsuite.mocking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.internal.util.MockUtil.isMock;
import static org.mockito.internal.util.MockUtil.isSpy;

import java.util.concurrent.atomic.AtomicInteger;
import org.assertj.core.api.Assertions;
import org.dockbox.hartshorn.inject.annotations.Component;
import org.dockbox.hartshorn.inject.annotations.Inject;
import org.dockbox.hartshorn.inject.annotations.configuration.Singleton;
import org.dockbox.hartshorn.inject.provider.LifecycleType;
import org.dockbox.hartshorn.test.annotations.TestComponents;
import org.dockbox.hartshorn.test.junit.HartshornIntegrationTest;
import org.dockbox.hartshorn.test.mocking.MockComponent;
import org.dockbox.hartshorn.test.mocking.SpyComponent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@TestComponents({
    MockComponentTests.Greeter.class,
    MockComponentTests.HelloWorlder.class,
})
@HartshornIntegrationTest(includeBasePackages = false)
public class MockComponentTests {

    @MockComponent
    private Greeter greeter;

    @SpyComponent
    private HelloWorlder helloWorlder;

    @Inject
    private HelloWorlder injectedHelloWorlder;

    @MockComponent(LifecycleType.PROTOTYPE)
    private Runnable task;

    @Inject
    private Runnable injectedTask;

    @BeforeEach
    void setUp() {
        HelloWorlder.counter.set(0);
    }

    @Test
    void verifyMockComponentInjectedAndMocked() {
        assertThat(isMock(this.greeter)).isTrue();
    }

    @Test
    void verifySpyComponentInjectedAndSpied() {
        assertThat(isMock(this.helloWorlder)).isTrue();
        assertThat(isSpy(this.helloWorlder)).isTrue();
    }

    @Test
    void testGreeter() {
        // Greeter should be singleton instance, thus shared with HellWorlder. If the mock is
        // prototyped instead, this will result in a null response inside .greet().
        when(this.greeter.greeting()).thenReturn("Hello, mock!");
        this.helloWorlder.greet();
        verify(this.greeter, times(1)).greeting();
        verify(this.helloWorlder, times(1)).greet();
        assertThat(HelloWorlder.counter.get()).isEqualTo(1);
    }

    @Test
    void singletonMockIsSharedWithConstructorInjection() {
        assertThat(this.helloWorlder.greeter()).isSameAs(this.greeter);
    }

    @Test
    void prototypeMockIsCreatedPerInjectionPoint() {
        assertThat(isMock(this.task)).isTrue();
        assertThat(isMock(this.injectedTask)).isTrue();
        assertThat(this.injectedTask).isNotSameAs(this.task);
    }

    @Test
    void stubbingSpyAffectsCallsThroughInjectedComponent() {
        doNothing().when(this.helloWorlder).greet();

        this.injectedHelloWorlder.greet();

        verify(this.helloWorlder).greet();
        assertThat(HelloWorlder.counter.get()).isZero();
    }

    public interface Greeter {
        String greeting();
    }

    @Singleton
    public Greeter greeter() {
        // Bindings should be skipped, as the mock overrides them.
        return Assertions.fail("Should not be called");
    }

    @Component
    record HelloWorlder(Greeter greeter) {

        static AtomicInteger counter = new AtomicInteger(0);

        void greet() {
            counter.incrementAndGet();
            assertThat(this.greeter.greeting()).isEqualTo("Hello, mock!");
        }
    }
}
