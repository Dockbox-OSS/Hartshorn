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

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class MockitoMockComponentTests extends MockComponentTests {

    @Override
    protected boolean isMock(Object instance) {
        return mockingDetails(instance).isMock();
    }

    @Override
    protected boolean isSpy(Object instance) {
        return mockingDetails(instance).isSpy();
    }

    @Override
    protected void stubGreeting(Greeter greeter, String greeting) {
        when(greeter.greeting()).thenReturn(greeting);
    }

    @Override
    protected void suppressGreeting(HelloWorlder spy) {
        doNothing().when(spy).greet();
    }

    @Override
    protected void verifyGreeting(Greeter greeter) {
        verify(greeter).greeting();
    }

    @Override
    protected void verifyGreet(HelloWorlder spy) {
        verify(spy).greet();
    }
}
