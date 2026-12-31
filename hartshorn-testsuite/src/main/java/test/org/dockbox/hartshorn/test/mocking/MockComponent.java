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

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.dockbox.hartshorn.inject.annotations.Inject;
import org.dockbox.hartshorn.inject.annotations.configuration.Configuration;
import org.dockbox.hartshorn.inject.provider.LifecycleType;

/**
 * Annotation to mark a field as a mock component. A mock component can only mock existing
 * components, but not bindings. To mock a binding, you should use
 * {@link Configuration configurations} with explicit bindings instead.
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Inject
public @interface MockComponent {

    /**
     * The lifecycle type of the mock component. Note that prototype components can be difficult to configure, as they
     * are created each time they are requested, thus requiring post-processing for each instance.
     *
     * @return the lifecycle type
     */
    LifecycleType value() default LifecycleType.SINGLETON;
}
