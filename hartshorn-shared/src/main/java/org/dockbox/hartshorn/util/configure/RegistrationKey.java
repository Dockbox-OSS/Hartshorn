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

package org.dockbox.hartshorn.util.configure;

import java.util.Objects;

/**
 * Identifies a registration by type, name, or both. Names without a type share one
 * namespace per configurer regardless of the generic argument.
 *
 * @param <T> the registered value type
 * @param type optional type qualifier
 * @param name optional name qualifier
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
public record RegistrationKey<T>(Class<T> type, String name) {

    public RegistrationKey {
        if (type == null && name == null) {
            throw new IllegalArgumentException("A registration needs a type or name");
        }
        if (name != null && name.isBlank()) {
            throw new IllegalArgumentException("Registration name cannot be blank");
        }
    }

    /**
     * Creates a new registration key with the given type.
     *
     * @param type the type of the registration key
     * @param <T> the type of the registration key
     * @return a new registration key with the given type
     */
    public static <T> RegistrationKey<T> of(Class<T> type) {
        return new RegistrationKey<>(Objects.requireNonNull(type), null);
    }

    /**
     * Creates a new registration key with the given name.
     *
     * @param name the name of the registration key
     * @param <T> the type of the registration key
     * @return a new registration key with the given name
     */
    public static <T> RegistrationKey<T> of(String name) {
        return new RegistrationKey<>(null, Objects.requireNonNull(name));
    }

    /**
     * Creates a new registration key with the given type and name.
     *
     * @param type the type of the registration key
     * @param name the name of the registration key
     * @param <T> the type of the registration key
     * @return a new registration key with the given type and name
     */
    public static <T> RegistrationKey<T> of(Class<T> type, String name) {
        return new RegistrationKey<>(Objects.requireNonNull(type), Objects.requireNonNull(name));
    }
}
