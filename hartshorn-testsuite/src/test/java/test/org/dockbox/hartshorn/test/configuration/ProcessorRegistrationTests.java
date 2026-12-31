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

package test.org.dockbox.hartshorn.test.configuration;

import static org.assertj.core.api.Assertions.assertThat;

import org.dockbox.hartshorn.inject.InjectionCapableApplication;
import org.dockbox.hartshorn.inject.binding.HierarchicalBinder;
import org.dockbox.hartshorn.inject.processing.ComponentPostProcessor;
import org.dockbox.hartshorn.inject.processing.ComponentPreProcessor;
import org.dockbox.hartshorn.inject.processing.ComponentProcessingContext;
import org.dockbox.hartshorn.inject.processing.HierarchicalBinderPostProcessor;
import org.dockbox.hartshorn.inject.scope.Scope;
import org.dockbox.hartshorn.test.junit.HartshornIntegrationTest;
import org.junit.jupiter.api.Test;

@HartshornIntegrationTest(
        includeBasePackages = false,
        componentPreProcessors = ProcessorRegistrationTests.Pre.class,
        componentPostProcessors = ProcessorRegistrationTests.Post.class,
        binderPostProcessors = ProcessorRegistrationTests.Binding.class)
class ProcessorRegistrationTests {

    @Test
    void constructsEachDeclaredProcessorOncePerApplication() {
        assertThat(Pre.instances).as("component pre-processor").isOne();
        assertThat(Post.instances).as("component post-processor").isOne();
        assertThat(Binding.instances).as("binder post-processor").isOne();
    }

    public static class Pre extends ComponentPreProcessor {
        static int instances;

        public Pre() {
            instances++;
        }

        @Override
        public <T> void process(InjectionCapableApplication application, ComponentProcessingContext<T> context) {}
    }

    public static class Post extends ComponentPostProcessor {
        static int instances;

        public Post() {
            instances++;
        }
    }

    public static class Binding implements HierarchicalBinderPostProcessor {
        static int instances;

        public Binding() {
            instances++;
        }

        @Override
        public void process(InjectionCapableApplication application, Scope scope, HierarchicalBinder binder) {}

        @Override
        public int priority() {
            return 0;
        }
    }
}
