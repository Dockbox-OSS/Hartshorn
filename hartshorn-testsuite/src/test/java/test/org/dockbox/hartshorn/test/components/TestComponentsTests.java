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

package test.org.dockbox.hartshorn.test.components;

import static org.assertj.core.api.Assertions.assertThat;
import static org.dockbox.hartshorn.test.HartshornAssertions.assertThat;

import org.dockbox.hartshorn.inject.annotations.Component;
import org.dockbox.hartshorn.inject.annotations.Inject;
import org.dockbox.hartshorn.inject.component.ComponentRegistry;
import org.dockbox.hartshorn.test.annotations.TestComponents;
import org.dockbox.hartshorn.test.junit.HartshornIntegrationTest;
import org.junit.jupiter.api.Test;

@HartshornIntegrationTest(includeBasePackages = false)
public class TestComponentsTests extends SharedComponentsFixture {

    @Test
    void inheritsClassComponentsWithoutMethodComponents(@Inject ComponentRegistry registry) {
        assertThat(registry.container(Shared.class)).present();
        assertThat(registry.container(Local.class)).absent();
    }

    @Test
    @TestComponents(Local.class)
    void combinesMethodAndInheritedComponents(@Inject ComponentRegistry registry) {
        assertThat(registry.container(Shared.class)).present();
        assertThat(registry.container(Local.class)).present();
    }

    @Test
    @TestComponents(Local.class)
    void standaloneComponentsReceiveDependenciesWithoutScanning(@Inject Local local) {
        assertThat(local.shared).isNotNull();
    }

    @Test
    @TestComponents(Shared.class)
    void duplicateDeclarationResolvesOneSingleton(@Inject Shared first, @Inject Shared second) {
        assertThat(first).isNotNull();
        assertThat(second).isSameAs(first);
    }

    @Component
    public static class Local {
        private final Shared shared;

        @Inject
        public Local(Shared shared) {
            this.shared = shared;
        }
    }
}
