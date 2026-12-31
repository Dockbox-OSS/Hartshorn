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

package test.org.dockbox.hartshorn.test.mocking.mockito;

import test.org.dockbox.hartshorn.test.mocking.MockProvider;
import org.mockito.Mockito;

/**
 * Mockito implementation of the Test Suite mock provider.
 *
 * @since 0.8.0
 */
public class MockitoMockProvider implements MockProvider {

    @Override
    public <T> T mock(Class<T> type) {
        return Mockito.mock(type);
    }

    @Override
    public <T> T spy(T instance) {
        return Mockito.spy(instance);
    }

    @Override
    public boolean isMock(Object instance) {
        return Mockito.mockingDetails(instance).isMock();
    }

    @Override
    public void clearCaches() {
        Mockito.clearAllCaches();
    }
}
