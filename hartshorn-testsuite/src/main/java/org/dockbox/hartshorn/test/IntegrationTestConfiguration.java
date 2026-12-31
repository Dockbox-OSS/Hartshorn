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

package org.dockbox.hartshorn.test;

import java.lang.reflect.AnnotatedElement;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import org.dockbox.hartshorn.test.junit.HartshornIntegrationTest;
import org.dockbox.hartshorn.util.types.TypeUtils;

/**
 * Test declarations in precedence order, with method settings before inherited class settings.
 */
public record IntegrationTestConfiguration(List<HartshornIntegrationTest> declarations) {

    public IntegrationTestConfiguration {
        declarations = List.copyOf(declarations);
    }

    public static IntegrationTestConfiguration resolve(List<AnnotatedElement> sources) {
        return new IntegrationTestConfiguration(sources.stream()
                .map(source -> source.getAnnotation(HartshornIntegrationTest.class))
                .filter(Objects::nonNull)
                .toList());
    }

    public HartshornIntegrationTest settings() {
        return this.declarations.isEmpty()
                ? TypeUtils.annotation(HartshornIntegrationTest.class)
                : this.declarations.getFirst();
    }

    public Class<?> mainClass(Class<?> testClass) {
        for (HartshornIntegrationTest declaration : this.declarations) {
            if (declaration.mainClass() != Void.class) {
                return declaration.mainClass();
            }
        }
        return testClass;
    }

    public <T> List<T> combined(Function<HartshornIntegrationTest, T[]> attribute) {
        return this.declarations.reversed().stream()
                .flatMap(declaration -> Arrays.stream(attribute.apply(declaration)))
                .distinct()
                .toList();
    }
}
