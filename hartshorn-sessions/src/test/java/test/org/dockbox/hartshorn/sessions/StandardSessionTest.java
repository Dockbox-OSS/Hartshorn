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

package test.org.dockbox.hartshorn.sessions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.dockbox.hartshorn.test.HartshornAssertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.dockbox.hartshorn.sessions.Session;
import org.dockbox.hartshorn.sessions.StandardSessionFactory;
import org.dockbox.hartshorn.sessions.expiration.AbsoluteSessionExpirationPolicy;
import org.dockbox.hartshorn.sessions.expiration.IdleSessionExpirationPolicy;
import org.dockbox.hartshorn.sessions.id.LongSessionId;
import org.junit.jupiter.api.Test;

class StandardSessionTest {

    private static final Instant CREATED_AT = Instant.parse("2026-01-01T00:00:00Z");

    private final Session session = new StandardSessionFactory().create(new LongSessionId(1), CREATED_AT);

    @Test
    void factoryInitializesSessionWithoutExpiration() {
        assertThat(this.session.id()).isEqualTo(new LongSessionId(1));
        assertThat(this.session.createdAt()).isEqualTo(CREATED_AT);
        assertThat(this.session.lastAccessedAt()).isEqualTo(CREATED_AT);
        assertThat(this.session.expiresAt()).absent();
    }

    @Test
    void touchDoesNotMoveLastAccessBackwards() {
        Instant later = CREATED_AT.plusSeconds(10);
        this.session.touch(later);
        this.session.touch(CREATED_AT.plusSeconds(5));

        assertThat(this.session.lastAccessedAt()).isEqualTo(later);
        assertThat(this.session.createdAt()).isEqualTo(CREATED_AT);
    }

    @Test
    void expirationCanBeSetAndCleared() {
        Instant expiration = CREATED_AT.plusSeconds(30);
        this.session.expiresAt(expiration);
        assertThat(this.session.expiresAt()).contains(expiration);

        this.session.expiresAt(null);
        assertThat(this.session.expiresAt()).absent();
    }

    @Test
    void absoluteAndIdlePoliciesUseDifferentTimestamps() {
        Instant accessedAt = CREATED_AT.plusSeconds(10);
        this.session.touch(accessedAt);
        Duration timeout = Duration.ofSeconds(30);

        assertThat(new AbsoluteSessionExpirationPolicy(timeout).expiresAt(this.session))
                .contains(CREATED_AT.plus(timeout));
        assertThat(new IdleSessionExpirationPolicy(timeout).expiresAt(this.session))
                .contains(accessedAt.plus(timeout));
    }
}
