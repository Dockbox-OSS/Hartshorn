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

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.dockbox.hartshorn.sessions.Session;
import org.dockbox.hartshorn.sessions.SessionId;
import org.dockbox.hartshorn.sessions.SessionManager;
import org.dockbox.hartshorn.util.option.Option;

/**
 * Simple implementation of {@link WebSessionContext} that uses a {@link WebSessionIdTransport} to store and retrieve
 * session IDs. Rotated sessions are stored internally, and
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
public class SimpleWebSessionContext implements WebSessionContext {

    private final HttpServletRequest request;
    private final HttpServletResponse response;
    private final SessionManager sessionManager;
    private final WebSessionIdTransport transport;

    private SessionId attachedSessionId;

    public SimpleWebSessionContext(
            HttpServletRequest request,
            HttpServletResponse response,
            SessionManager sessionManager,
            WebSessionIdTransport transport
    ) {
        this.request = request;
        this.response = response;
        this.sessionManager = sessionManager;
        this.transport = transport;
    }

    @Override
    public Option<Session> find() {
        return this.findId()
                .flatMap(this.sessionManager::find)
                .peek(this::attachSession);
    }

    @Override
    public Session require() {
        return this.find().orElseGet(this::createSession);
    }

    @Override
    public SessionId rotate() {
        return this.find()
                .map(session -> {
                    SessionId sessionId = this.sessionManager.rotate(session);
                    this.attachSession(session);
                    return sessionId;
                })
                .orElseGet(() -> this.createSession().id());
    }

    @Override
    public void invalidate() {
        this.findId().peek(this.sessionManager::invalidate);
    }

    private Session createSession() {
        Session session = this.sessionManager.create();
        this.attachSession(session);
        return session;
    }

    private void attachSession(Session session) {
        this.attachedSessionId = session.id();
        this.transport.write(session, this.response);
    }

    private Option<SessionId> findId() {
        return Option.of(this.attachedSessionId)
                .orComputeFlat(() -> this.transport.find(this.request))
                .peek(this.sessionManager::access);
    }
}
