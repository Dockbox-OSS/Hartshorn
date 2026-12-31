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

/**
 * Provides access to mocking functionality within the test suite. This typically delegates directly to a dedicated
 * mocking framework.
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
public interface MockProvider {

    /**
     * Creates a mock instance of the specified type.
     *
     * @param type The class type to create a mock for.
     * @param <T> The type of the mock instance.
     * @return A mock instance of the specified type.
     */
    <T> T mock(Class<T> type);

    /**
     * Creates a spy instance of the specified object.
     *
     * @param instance The object to create a spy for.
     * @param <T> The type of the spy instance.
     * @return A spy instance of the specified object.
     */
    <T> T spy(T instance);

    /**
     * Determines if the specified instance is a mock.
     *
     * @param instance The instance to check.
     * @return True if the instance is a mock, false otherwise.
     */
    boolean isMock(Object instance);

    /**
     * Clears any internal caches used by the mock provider, typically
     * to reset the state of the mock provider between tests.
     */
    default void clearCaches() {}
}
