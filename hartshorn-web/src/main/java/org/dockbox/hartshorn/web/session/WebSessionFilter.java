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
import java.io.IOException;
import org.dockbox.hartshorn.sessions.SessionManager;
import org.dockbox.hartshorn.web.message.RequestAttributes;

/**
 * Filter to attach {@link WebSessionContext}s to incoming requests. The context mirrors any attached session IDs to the
 * response. Session contexts are available under the {@link RequestAttributes#REQUEST_SESSION} attribute. Note that the
 * mere presence of the session context does not guarantee that a session active, this is only the case if the request
 * carries a valid session ID, or a session is created during the request lifecycle.
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
public class WebSessionFilter extends HttpFilter {

    private final SessionManager sessionManager;
    private final WebSessionIdTransport transport;

    public WebSessionFilter(SessionManager sessionManager, WebSessionIdTransport transport) {
        this.sessionManager = sessionManager;
        this.transport = transport;
    }

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        WebSessionContext sessionContext = new SimpleWebSessionContext(req, res, this.sessionManager, this.transport);
        req.setAttribute(RequestAttributes.REQUEST_SESSION, sessionContext);
        chain.doFilter(req, res);
    }
}
