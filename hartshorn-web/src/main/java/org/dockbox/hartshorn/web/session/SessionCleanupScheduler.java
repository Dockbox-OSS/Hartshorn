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

package org.dockbox.hartshorn.web.session;

import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.dockbox.hartshorn.launchpad.ApplicationContext;
import org.dockbox.hartshorn.launchpad.lifecycle.LifecycleObserver;
import org.dockbox.hartshorn.sessions.Session;
import org.dockbox.hartshorn.sessions.SessionId;
import org.dockbox.hartshorn.sessions.SessionLifecycleListener;
import org.dockbox.hartshorn.sessions.SessionManager;
import org.dockbox.hartshorn.web.session.codec.SessionIdCodec;
import org.slf4j.Logger;

/**
 * Scheduler to automatically clean up expired sessions. As sessions are lazily expired by default, this scheduler
 * can be used to proactively clean up expired sessions rather than waiting for the session to be accessed again, which
 * commonly results in a large number of expired sessions being stored in memory.
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
public class SessionCleanupScheduler implements LifecycleObserver {

    private final ScheduledExecutorService executor;
    private final SessionManager manager;
    private final SessionIdCodec<?> codec;
    private final Logger logger;
    private final Duration interval;

    private ScheduledFuture<?> task;

    public SessionCleanupScheduler(SessionManager manager, SessionIdCodec<?> codec, Logger logger, Duration interval) {
        this.manager = manager;
        this.codec = codec;
        this.logger = logger;
        this.interval = interval;
        this.executor = Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform()
                .name("hartshorn-session-cleanup")
                .daemon(true)
                .factory());
    }

    @Override
    public void onStarted(ApplicationContext applicationContext) {
        Set<SessionId> sessions = new HashSet<>();
        this.manager.addListener(new SessionLifecycleListener() {
            @Override
            public void onSessionCreated(Session session) {
                sessions.add(session.id());
            }

            @Override
            public void onSessionInvalidated(Session session) {
                sessions.remove(session.id());
            }
        });
        this.task = this.executor.scheduleWithFixedDelay(
                createCleanupTask(this.manager, this.codec, this.logger, sessions),
                this.interval.toMillis(),
                this.interval.toMillis(),
                TimeUnit.MILLISECONDS);
    }

    @Override
    public void onExit(ApplicationContext applicationContext) {
        this.task.cancel(true);
        this.executor.close();
    }

    private Runnable createCleanupTask(
            SessionManager manager, SessionIdCodec<?> codec, Logger logger, Set<SessionId> sessions) {
        // Don't remove sessions manually here, as the listener will handle it directly. To avoid
        // ConcurrentModificationExceptions, copy the collection first.
        return () -> Set.copyOf(sessions).forEach(session -> {
            // Manager will invalidate sessions if they are expired, so just check if the session is removed.
            boolean removed = manager.find(session).absent();
            if (removed) {
                logger.debug("Removed expired session: {}", codec.encode(session));
            }
        });
    }
}
