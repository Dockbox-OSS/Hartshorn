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
package test.org.dockbox.hartshorn.test.mocking

import io.mockk.Runs
import io.mockk.every
import io.mockk.isMockKMock
import io.mockk.just
import io.mockk.verify

class MockKMockComponentTests : MockComponentTests() {

    override fun isMock(instance: Any): Boolean = isMockKMock(instance, spy = true)

    override fun isSpy(instance: Any): Boolean = isMockKMock(instance, regular = false, spy = true)

    override fun stubGreeting(greeter: Greeter, greeting: String) {
        every { greeter.greeting() } returns greeting
    }

    override fun suppressGreeting(spy: HelloWorlder) {
        every { spy.greet() } just Runs
    }

    override fun verifyGreeting(greeter: Greeter) {
        verify(exactly = 1) { greeter.greeting() }
    }

    override fun verifyGreet(spy: HelloWorlder) {
        verify(exactly = 1) { spy.greet() }
    }
}
