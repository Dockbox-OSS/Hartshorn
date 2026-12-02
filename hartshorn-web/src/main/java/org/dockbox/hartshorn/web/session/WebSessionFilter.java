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

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.dockbox.hartshorn.sessions.SessionManager;
import org.dockbox.hartshorn.web.message.RequestAttributes;

import java.io.IOException;

public class WebSessionFilter extends HttpFilter {

    private final SessionManager sessionManager;
    private final WebSessionIdTransport transport;

    public WebSessionFilter(SessionManager sessionManager, WebSessionIdTransport transport) {
        this.sessionManager = sessionManager;
        this.transport = transport;
    }

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws IOException, ServletException {
        SimpleWebSessionContext sessionContext = new SimpleWebSessionContext(req, this.sessionManager, this.transport);
        req.setAttribute(RequestAttributes.REQUEST_SESSION, sessionContext);
        chain.doFilter(req, res);
        // Only write the session ID if it was present in the request or was created during handling. Rotated sessions
        // are supported.
        // TODO: This is after the response is written.. need to be sooner somewhere
        sessionContext.find().peek(session -> this.transport.write(session.id(), res));
    }
}
