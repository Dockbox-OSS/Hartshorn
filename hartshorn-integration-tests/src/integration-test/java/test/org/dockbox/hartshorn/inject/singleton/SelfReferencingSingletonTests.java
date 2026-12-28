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

package test.org.dockbox.hartshorn.inject.singleton;

import java.util.function.Supplier;
import org.dockbox.hartshorn.inject.ComponentKey;
import org.dockbox.hartshorn.inject.annotations.Inject;
import org.dockbox.hartshorn.inject.binding.Binder;
import org.dockbox.hartshorn.inject.provider.ComponentProvider;
import org.dockbox.hartshorn.inject.provider.selection.ExactPriorityProviderSelectionStrategy;
import org.dockbox.hartshorn.test.junit.HartshornIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@HartshornIntegrationTest(includeBasePackages = false)
public class SelfReferencingSingletonTests {

    @Inject
    private Binder binder;

    @Inject
    private ComponentProvider provider;

    @Test
    @DisplayName("GH-1204: Singleton cache should track priorities of singleton instances")
    void testSelfReferencingSingletons() {
        binder.bind(Sample.class).priority(1).lazySingleton(Sample.class);
        binder.bind(Sample.class)
                .priority(2)
                .lazySingleton(_ -> new LazySampleDelegate(() -> provider.get(ComponentKey.builder(Sample.class)
                        .selectionStrategy(new ExactPriorityProviderSelectionStrategy(1))
                        .build())));
        Sample sample = provider.get(Sample.class);
        sample.execute();
    }

    static class Sample {
        void execute() {}
    }

    static class LazySampleDelegate extends Sample {

        private final Supplier<Sample> delegate;

        LazySampleDelegate(Supplier<Sample> delegate) {
            this.delegate = delegate;
        }

        @Override
        void execute() {
            delegate.get().execute();
        }
    }
}
