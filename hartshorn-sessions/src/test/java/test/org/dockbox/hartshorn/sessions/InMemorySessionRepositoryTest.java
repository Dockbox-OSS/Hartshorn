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

import java.time.Instant;
import org.dockbox.hartshorn.sessions.InMemorySessionRepository;
import org.dockbox.hartshorn.sessions.Session;
import org.dockbox.hartshorn.sessions.SessionIdConflictException;
import org.dockbox.hartshorn.sessions.StandardSessionFactory;
import org.dockbox.hartshorn.sessions.id.LongSessionId;
import org.junit.jupiter.api.Test;

class InMemorySessionRepositoryTest {

    private final InMemorySessionRepository repository = new InMemorySessionRepository();
    private final LongSessionId originalId = new LongSessionId(1);
    private final LongSessionId newId = new LongSessionId(2);
    private final StandardSessionFactory factory = new StandardSessionFactory();
    private final Session session = this.factory.create(this.originalId, Instant.EPOCH);

    @Test
    void savesAndFindsSessionByValueEqualId() {
        assertThat(this.repository.find(this.originalId)).absent();
        assertThat(this.repository.save(this.session)).isSameAs(this.session);
        assertThat(this.repository.save(this.session)).isSameAs(this.session);
        assertThat(this.repository.find(new LongSessionId(1))).value().isSameAs(this.session);
    }

    @Test
    void duplicateIdLeavesOriginalSessionRegistered() {
        this.repository.save(this.session);
        Session duplicate = this.factory.create(new LongSessionId(1), Instant.EPOCH);

        assertThatExceptionOfType(SessionIdConflictException.class).isThrownBy(() -> this.repository.save(duplicate));
        assertThat(this.repository.find(this.originalId)).value().isSameAs(this.session);
        assertThat(this.repository.delete(duplicate)).isFalse();
    }

    @Test
    void rotatingMovesSessionToNewId() {
        this.repository.save(this.session);

        assertThat(this.repository.rotate(this.session, this.newId)).isEqualTo(this.newId);
        assertThat(this.session.id()).isEqualTo(this.newId);
        assertThat(this.repository.find(this.originalId)).absent();
        assertThat(this.repository.find(this.newId)).value().isSameAs(this.session);
        assertThat(this.repository.save(this.session)).isSameAs(this.session);
    }

    @Test
    void conflictingRotationPreservesBothSessions() {
        Session other = this.factory.create(this.newId, Instant.EPOCH);
        this.repository.save(this.session);
        this.repository.save(other);

        assertThatExceptionOfType(SessionIdConflictException.class)
                .isThrownBy(() -> this.repository.rotate(this.session, this.newId));
        assertThat(this.session.id()).isEqualTo(this.originalId);
        assertThat(this.repository.find(this.originalId)).value().isSameAs(this.session);
        assertThat(this.repository.find(this.newId)).value().isSameAs(other);
    }

    @Test
    void rejectsRotationForUnregisteredSession() {
        assertThatExceptionOfType(IllegalStateException.class)
                .isThrownBy(() -> this.repository.rotate(this.session, this.newId));
        assertThat(this.session.id()).isEqualTo(this.originalId);
        assertThat(this.repository.find(this.newId)).absent();
    }

    @Test
    void rejectsSavingSessionWhoseIdChangedOutsideRepository() {
        this.repository.save(this.session);
        this.session.rotate(this.newId);

        assertThatExceptionOfType(IllegalStateException.class).isThrownBy(() -> this.repository.save(this.session));
        assertThat(this.repository.find(this.originalId)).value().isSameAs(this.session);
        assertThat(this.repository.find(this.newId)).absent();
    }

    @Test
    void deletingByIdOrSessionRemovesBothMappings() {
        this.repository.save(this.session);
        assertThat(this.repository.delete(this.originalId)).isTrue();
        assertThat(this.repository.delete(this.session)).isFalse();

        this.repository.save(this.session);
        assertThat(this.repository.delete(this.session)).isTrue();
        assertThat(this.repository.delete(this.originalId)).isFalse();
        assertThat(this.repository.find(this.originalId)).absent();
    }
}
