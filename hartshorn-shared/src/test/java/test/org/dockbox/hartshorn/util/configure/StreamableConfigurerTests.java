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

package test.org.dockbox.hartshorn.util.configure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.dockbox.hartshorn.context.SimpleSingleElementContext;
import org.dockbox.hartshorn.util.configure.ContextualInitializer;
import org.dockbox.hartshorn.util.configure.RegistrationKey;
import org.dockbox.hartshorn.util.configure.StreamableConfigurer;
import org.junit.jupiter.api.Test;

class StreamableConfigurerTests {

    private final StreamableConfigurer<String, Object> configurer = StreamableConfigurer.empty();
    private final RegistrationKey<String> first = RegistrationKey.of("first");
    private final RegistrationKey<String> last = RegistrationKey.of(String.class, "last");

    @Test
    void forwardReferencesOrderInitializationWithoutEagerEvaluation() {
        List<String> calls = new ArrayList<>();
        this.configurer
                .register(this.last)
                .after(Integer.class)
                .add(() -> {
                    calls.add("last");
                    return "end";
                })
                .register(Integer.class)
                .after(this.first)
                .add(context -> {
                    calls.add("middle");
                    return context.input().length();
                })
                .register(this.first)
                .add(() -> {
                    calls.add("first");
                    return "start";
                });
        assertEquals(3, this.configurer.stream().count());
        assertTrue(calls.isEmpty());
        assertEquals(List.of("start", 3, "end"), this.configurer.initialize(SimpleSingleElementContext.create("abc")));
        assertEquals(List.of("first", "middle", "last"), calls);
    }

    @Test
    void resolvesEqualKeysAndPrioritizesListPositionAmongEligibleEntries() {
        this.configurer
                .register(this.last)
                .add("end")
                .register(this.first)
                .before(RegistrationKey.of(String.class, "last"))
                .add("one")
                .register(Integer.class)
                .before(this.last)
                .add(2)
                .insert(0, "anonymous");
        assertEquals(List.of("anonymous", "one", 2, "end"), this.configurer.initialize(null));
    }

    @Test
    void rejectsDuplicateKeysAndRechecksMissingTargetsAfterRemoval() {
        this.configurer.register(this.first).before(Integer.class).add("one");
        assertThrows(IllegalStateException.class, this.configurer::stream);
        this.configurer.register(Integer.class).add(2);
        assertThrows(
                IllegalArgumentException.class,
                () -> this.configurer
                        .register(RegistrationKey.of(Integer.class))
                        .add(3));
        assertEquals(List.of("one", 2), this.configurer.initialize(null));
        this.configurer.removeRegistration(Integer.class);
        assertThrows(IllegalStateException.class, this.configurer::stream);
        this.configurer.removeRegistration(this.first);
        assertEquals(0, this.configurer.stream().count());
    }

    @Test
    void optionalTargetsAndBuilderChangesRespectSnapshots() {
        var builder = this.configurer.register(this.last).afterIfPresent(this.first);
        builder.add("end");
        builder.before(Integer.class);
        var snapshot = this.configurer.stream();
        this.configurer.register(this.first).add("start");
        assertEquals(List.of("start", "end"), this.configurer.initialize(null));
        this.configurer.clear();
        assertEquals("end", snapshot.findFirst().orElseThrow().initialize(null));
    }

    @Test
    void rejectsCyclesBeforeRunningAnyInitializer() {
        AtomicInteger calls = new AtomicInteger();
        this.configurer
                .add(calls::incrementAndGet)
                .register(this.first)
                .before(this.last)
                .add("a")
                .register(this.last)
                .before(this.first)
                .add("b");
        var exception = assertThrows(IllegalStateException.class, () -> this.configurer.initialize(null));
        assertTrue(exception.getMessage().contains("first"));
        assertTrue(exception.getMessage().contains("last"));
        assertEquals(0, calls.get());
    }

    @Test
    void anonymousDuplicatesRemainRemovableByInitializer() {
        ContextualInitializer<String, Object> initializer = context -> "a";
        this.configurer
                .addAll(initializer, initializer)
                .insert(1, "b")
                .remove(initializer)
                .remove(null);
        assertEquals(List.of("b", "a"), this.configurer.initialize(null));
        assertSame(initializer, this.configurer.stream().toList().get(1));
        assertThrows(IndexOutOfBoundsException.class, () -> this.configurer.insert(3, "c"));
    }

    @Test
    void keyedInitializerCanBeRemovedByOriginalReference() {
        ContextualInitializer<String, Object> initializer = context -> "value";
        this.configurer.register(Object.class).add(initializer).remove(initializer);
        assertEquals(0, this.configurer.stream().count());
    }

    @Test
    void multipleConstraintsApplyToTheSameEntry() {
        this.configurer
                .register(this.last)
                .add("end")
                .register(Integer.class)
                .before(this.last)
                .after(this.first)
                .add(2)
                .register(this.first)
                .add("start");
        assertEquals(List.of("start", 2, "end"), this.configurer.initialize(null));
    }

    @Test
    void afterPrefersTheTargetOverUnrelatedReadyEntries() {
        var auth = RegistrationKey.of(String.class, "auth");
        var logging = RegistrationKey.of(String.class, "logging");
        this.configurer
                .register(auth)
                .add("AuthFilter")
                .add("TraceFilter")
                .register(logging)
                .after(auth)
                .add("LoggingFilter");
        assertEquals(List.of("AuthFilter", "LoggingFilter", "TraceFilter"), this.configurer.initialize(null));
    }

    @Test
    void afterKeepsSiblingOrderAndFollowsNestedTargetsFirst() {
        this.configurer
                .register(this.first)
                .add("start")
                .add("unrelated")
                .register(Integer.class)
                .afterIfPresent(this.first)
                .add(1)
                .register(this.last)
                .after(this.first)
                .add("end")
                .register(Long.class)
                .after(Integer.class)
                .add(2L);
        assertEquals(List.of("start", 1, 2L, "end", "unrelated"), this.configurer.initialize(null));
    }

    @Test
    void afterWaitsForAllRequiredPredecessors() {
        this.configurer
                .register(this.first)
                .add("start")
                .register(Integer.class)
                .add(1)
                .add("unrelated")
                .register(this.last)
                .after(this.first)
                .after(Integer.class)
                .add("end");
        assertEquals(List.of("start", 1, "end", "unrelated"), this.configurer.initialize(null));
    }
}
