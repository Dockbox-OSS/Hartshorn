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

package org.dockbox.hartshorn.sessions;

import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.event.Level;

public class SessionLifecycleLoggingListener implements SessionLifecycleListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(SessionLifecycleLoggingListener.class);

    private final Level level;

    public SessionLifecycleLoggingListener(Level level) {
        this.level = level;
    }

    @Override
    public void onSessionCreated(Session session) {
        LOGGER.atLevel(this.level)
                .setMessage("Session created: {}")
                .addArgument(session.id())
                .log();
    }

    @Override
    public void onSessionAccessed(Session session) {
        LOGGER.atLevel(this.level)
                .setMessage("Session accessed: {}")
                .addArgument(session.id())
                .log();
    }

    @Override
    public void onSessionRotated(Session session, SessionId previousId) {
        LOGGER.atLevel(this.level)
                .setMessage("Session rotated: {} -> {}")
                .addArgument(previousId)
                .addArgument(session.id())
                .log();
    }

    @Override
    public void onSessionInvalidated(Session session) {
        LOGGER.atLevel(this.level)
                .setMessage("Session invalidated: {}")
                .addArgument(session.id())
                .log();
    }

    @Override
    public void onSessionExpired(Session session) {
        LOGGER.atLevel(this.level)
                .setMessage("Session expired: {}")
                .addArgument(session.id())
                .log();
    }

    @Override
    public void onSessionExpirationChanged(Session session, Instant previousExpiration) {
        Instant newExpiration = session.expiresAt().orNull();
        LOGGER.atLevel(this.level)
                .setMessage("Session expiration changed: {} -> {}")
                .addArgument(previousExpiration)
                .addArgument(newExpiration)
                .log();
    }
}
