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

package test.org.dockbox.hartshorn.test.mocking;

import org.dockbox.hartshorn.inject.annotations.Inject;
import org.dockbox.hartshorn.test.annotations.TestComponents;
import org.dockbox.hartshorn.test.junit.HartshornIntegrationTest;
import org.dockbox.hartshorn.test.mocking.MockComponent;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

@TestComponents(DisabledMockingTests.Greeter.class)
@HartshornIntegrationTest(includeBasePackages = false, enableMocking = false)
public class DisabledMockingTests {

    @MockComponent
    private Greeter greeter;

    @Test
    void normalInjectionResolvesRealComponentWithoutProvider(@Inject Greeter injected) {
        Assertions.assertEquals("Hello", injected.greet());
    }

    public static class Greeter {
        String greet() {
            return "Hello";
        }
    }
}
