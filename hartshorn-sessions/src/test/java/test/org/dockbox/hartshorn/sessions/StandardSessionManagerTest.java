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
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.dockbox.hartshorn.test.HartshornAssertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.dockbox.hartshorn.sessions.InMemorySessionRepository;
import org.dockbox.hartshorn.sessions.Session;
import org.dockbox.hartshorn.sessions.SessionId;
import org.dockbox.hartshorn.sessions.SessionLifecycleListener;
import org.dockbox.hartshorn.sessions.SessionManager;
import org.dockbox.hartshorn.sessions.StandardSessionFactory;
import org.dockbox.hartshorn.sessions.StandardSessionManager;
import org.dockbox.hartshorn.sessions.expiration.IdleSessionExpirationPolicy;
import org.dockbox.hartshorn.sessions.id.LongSessionId;
import org.dockbox.hartshorn.test.HartshornAssertions;
import org.dockbox.hartshorn.util.option.Option;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.dockbox.hartshorn.test.HartshornAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

class StandardSessionManagerTest {

    private static final Duration TIMEOUT = Duration.ofMinutes(5);
    private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");

    private final InMemorySessionRepository repository = new InMemorySessionRepository();
    private final StandardSessionFactory factory = new StandardSessionFactory();
    private final AtomicLong nextId = new AtomicLong();
    private final RecordingListener listener = new RecordingListener();

    private Instant now = START;
    private final InstantSource timeSource = () -> this.now;
    private final Clock clock = this.timeSource.withZone(ZoneOffset.UTC);

    private final StandardSessionManager manager = new StandardSessionManager(
            this.repository,
            this.factory,
            () -> new LongSessionId(this.nextId.incrementAndGet()),
            new IdleSessionExpirationPolicy(TIMEOUT),
            this.clock);

    @BeforeEach
    void registerListener() {
        this.manager.addListener(this.listener);
    }

    @Test
    void createsAndStoresSessionWithInitialExpiration() {
        Session session = this.manager.create();

        assertThat(session.id()).isEqualTo(new LongSessionId(1));
        assertThat(session.createdAt()).isEqualTo(START);
        assertThat(session.expiresAt()).contains(START.plus(TIMEOUT));
        assertThat(this.repository.find(session.id())).value().isSameAs(session);
        assertThat(this.listener.events).contains("expirationChanged", "created");
        assertThat(this.listener.lastSession).isSameAs(session);
    }

    @Test
    void findLeavesSessionUntouchedWhileAccessRefreshesIdleExpiration() {
        Session session = this.manager.create();
        this.listener.events.clear();
        this.now = START.plusSeconds(60);

        assertThat(this.manager.find(session.id())).value().isSameAs(session);
        assertThat(session.lastAccessedAt()).isEqualTo(START);
        assertThat(session.expiresAt()).contains(START.plus(TIMEOUT));
        assertThat(this.listener.events).isEmpty();

        assertThat(this.manager.access(session.id())).value().isSameAs(session);
        assertThat(session.lastAccessedAt()).isEqualTo(this.now);
        assertThat(session.expiresAt()).contains(this.now.plus(TIMEOUT));
        assertThat(this.listener.previousExpiration).isEqualTo(START.plus(TIMEOUT));
        assertThat(this.listener.events).containsExactly("expirationChanged", "accessed");
        assertThat(this.listener.lastSession).isSameAs(session);
    }

    @Test
    void findExpiresSessionAtDeadlineAndNotifiesOnce() {
        Session session = this.manager.create();
        this.listener.events.clear();
        this.now = START.plus(TIMEOUT);

        assertThat(this.manager.find(session.id())).absent();
        assertThat(this.repository.find(session.id())).absent();
        assertThat(this.manager.find(session.id())).absent();
        assertThat(this.listener.events).containsExactly("invalidated", "expired");
        assertThat(this.listener.lastSession).isSameAs(session);
    }

    @Test
    void accessCannotReviveExpiredSession() {
        Session session = this.manager.create();
        this.listener.events.clear();
        this.now = START.plus(TIMEOUT).plusSeconds(1);

        assertThat(this.manager.access(session.id())).absent();
        assertThat(this.repository.find(session.id())).absent();
        assertThat(session.lastAccessedAt()).isEqualTo(START);
        assertThat(this.listener.events).containsExactly("invalidated", "expired");
    }

    @Test
    void rotatesSessionAndNotifiesWithPreviousId() {
        Session session = this.manager.create();
        SessionId previousId = session.id();
        this.listener.events.clear();

        SessionId newId = this.manager.rotate(session);

        assertThat(newId).isEqualTo(new LongSessionId(2));
        assertThat(session.id()).isEqualTo(newId);
        assertThat(this.manager.find(previousId)).absent();
        assertThat(this.manager.find(newId)).value().isSameAs(session);
        assertThat(this.listener.events).containsExactly("rotated");
        assertThat(this.listener.previousId).isEqualTo(previousId);
        assertThat(this.listener.lastSession).isSameAs(session);
    }

    @Test
    void rotatingExpiredSessionRemovesItAndFails() {
        Session session = this.manager.create();
        SessionId previousId = session.id();
        this.now = START.plus(TIMEOUT);

        assertThatExceptionOfType(IllegalStateException.class).isThrownBy(() -> this.manager.rotate(session));
        assertThat(session.id()).isEqualTo(previousId);
        assertThat(this.repository.find(previousId)).absent();
    }

    @Test
    void invalidatingByIdOnlyNotifiesForRegisteredSession() {
        Session session = this.manager.create();
        this.listener.events.clear();

        this.manager.invalidate(session.id());
        this.manager.invalidate(session.id());

        assertThat(this.repository.find(session.id())).absent();
        assertThat(this.listener.events).containsExactly("invalidated");
        assertThat(this.listener.lastSession).isSameAs(session);
    }

    @Test
    void removedListenerReceivesNoEvents() {
        this.manager.removeListener(this.listener);
        this.manager.create();

        assertThat(this.listener.events).isEmpty();
    }

    @Test
    void sessionWithoutExpirationRemainsAccessible() {
        SessionManager manager = new StandardSessionManager(
                this.repository, this.factory, () -> new LongSessionId(1), session -> Option.empty(), this.clock);
        Session session = manager.create();
        this.now = START.plus(Duration.ofDays(1));

        assertThat(manager.access(session.id())).value().isSameAs(session);
        assertThat(session.lastAccessedAt()).isEqualTo(this.now);
        assertThat(session.expiresAt()).absent();
    }

    private static class RecordingListener implements SessionLifecycleListener {

        private final List<String> events = new ArrayList<>();
        private Session lastSession;
        private SessionId previousId;
        private Instant previousExpiration;

        @Override
        public void onSessionCreated(Session session) {
            this.record("created", session);
        }

        @Override
        public void onSessionAccessed(Session session) {
            this.record("accessed", session);
        }

        @Override
        public void onSessionRotated(Session session, SessionId previousId) {
            this.previousId = previousId;
            this.record("rotated", session);
        }

        @Override
        public void onSessionInvalidated(Session session) {
            this.record("invalidated", session);
        }

        @Override
        public void onSessionExpired(Session session) {
            this.record("expired", session);
        }

        @Override
        public void onSessionExpirationChanged(Session session, Instant previousExpiration) {
            this.previousExpiration = previousExpiration;
            this.record("expirationChanged", session);
        }

        private void record(String event, Session session) {
            this.events.add(event);
            this.lastSession = session;
        }
    }
}
