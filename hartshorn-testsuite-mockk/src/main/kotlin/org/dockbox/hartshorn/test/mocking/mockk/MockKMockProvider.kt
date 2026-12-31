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

package org.dockbox.hartshorn.test.mocking.mockk

import io.mockk.clearMocks
import io.mockk.isMockKMock
import io.mockk.mockkClass
import io.mockk.spyk
import org.dockbox.hartshorn.test.mocking.MockProvider

/**
 * MockK implementation of the Test Suite mock provider.
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
class MockKMockProvider : MockProvider {

    private val mocks = mutableListOf<Any>()

    override fun <T : Any> mock(type: Class<T>): T = mockkClass(type.kotlin).also(mocks::add)

    override fun <T : Any> spy(instance: T): T = instance.javaClass.cast(spyk<Any>(instance)).also(mocks::add)

    override fun isMock(instance: Any?): Boolean = instance != null && isMockKMock(instance, spy = true)

    override fun clearCaches() {
        mocks.forEach { clearMocks(it) }
        mocks.clear()
    }
}
