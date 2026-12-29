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

package org.dockbox.hartshorn.test.mocking;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.dockbox.hartshorn.inject.annotations.Priority;
import org.dockbox.hartshorn.inject.annotations.configuration.Configuration;

/**
 * Annotation to mark a field as a spy component. A spy component can only wrap existing components,
 * but not bindings. To spy on a binding, you should use {@link Configuration configurations}
 * with explicit bindings instead.
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface SpyComponent {

    /**
     * Priority of the spy component. This should be higher than the priority of the original
     * component.
     *
     * @return the priority of the spy component
     */
    int priority() default Priority.DEFAULT_PRIORITY + 128;
}
