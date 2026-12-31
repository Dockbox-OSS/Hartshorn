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

import org.dockbox.hartshorn.spi.ServiceDiscoveryException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class MockComponentContextTests {

    @Test
    void cleanupWithoutMockingDoesNotRequireProvider() {
        new MockComponentContext().clearCaches();
    }

    @Test
    void missingProviderIdentifiesDependencyAndPreservesCause() {
        MockComponentContext context = new MockComponentContext();
        IllegalStateException failure = Assertions.assertThrows(IllegalStateException.class, context::provider);
        Assertions.assertInstanceOf(ServiceDiscoveryException.class, failure.getCause());
        Assertions.assertTrue(failure.getMessage().contains("hartshorn-testsuite-mockito"));
    }
}
