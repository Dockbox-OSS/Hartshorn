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

import org.dockbox.hartshorn.test.mocking.MockProvider;
import org.dockbox.hartshorn.test.mocking.mockito.MockitoMockProvider;
import org.junit.jupiter.api.Assertions;
import org.mockito.exceptions.misusing.DisabledMockException;

class MockitoProviderTests extends MockProviderTests {

    @Override
    protected Class<? extends MockProvider> expectedProviderType() {
        return MockitoMockProvider.class;
    }

    @Override
    protected void assertCachesCleared(MockProvider provider, Runnable mock) {
        Assertions.assertThrows(DisabledMockException.class, () -> provider.isMock(mock));
    }
}
