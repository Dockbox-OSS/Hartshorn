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

import org.dockbox.hartshorn.test.mocking.MockComponentContext;
import org.dockbox.hartshorn.test.mocking.MockProvider;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public abstract class MockProviderTests {

    protected abstract Class<? extends MockProvider> expectedProviderType();

    protected abstract void assertCachesCleared(MockProvider provider, Runnable mock);

    @Test
    void providerIsReusedWithinOneContextAndClearedAfterUse() {
        MockComponentContext context = new MockComponentContext();
        MockProvider provider = context.provider();
        Assertions.assertInstanceOf(this.expectedProviderType(), provider);
        Assertions.assertSame(provider, context.provider());
        Assertions.assertNotSame(provider, new MockComponentContext().provider());

        Runnable mock = provider.mock(Runnable.class);
        Assertions.assertTrue(provider.isMock(mock));
        context.clearCaches();
        this.assertCachesCleared(provider, mock);
    }
}
