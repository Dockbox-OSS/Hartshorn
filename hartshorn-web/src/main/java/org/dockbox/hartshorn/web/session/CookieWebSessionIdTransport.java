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

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import org.dockbox.hartshorn.sessions.Session;
import org.dockbox.hartshorn.sessions.SessionId;
import org.dockbox.hartshorn.util.option.Option;
import org.dockbox.hartshorn.web.session.codec.SessionIdCodec;

/**
 * Transport for {@link SessionId} that uses cookies to store and retrieve session IDs. If the session has a known
 * expiration time, the {@code Max-Age} attribute of the cookie is set to the remaining time until the session expires.
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
public class CookieWebSessionIdTransport implements WebSessionIdTransport {

    private final String cookieName;
    private final SessionIdCodec<?> codec;

    public CookieWebSessionIdTransport(String cookieName, SessionIdCodec<?> codec) {
        this.cookieName = cookieName;
        this.codec = codec;
    }

    @Override
    public Option<SessionId> find(HttpServletRequest request) {
        return Option.of(request.getCookies())
                .flatMap(cookies -> Option.of(Arrays.stream(cookies)
                        .filter(cookie -> cookie.getName().equals(this.cookieName))
                        .findFirst()
                        .map(Cookie::getValue)))
                .flatMap(this.codec::decode)
                .ofType(SessionId.class);
    }

    @Override
    public boolean write(Session session, HttpServletResponse response) {
        String encodedId = this.codec.encode(session.id());
        if (encodedId != null) {
            Cookie cookie = new Cookie(this.cookieName, encodedId);
            session.expiresAt().peek(expiration -> {
                cookie.setMaxAge(
                        (int) Duration.between(Instant.now(), expiration).getSeconds());
            });
            cookie.setSecure(true);
            cookie.setHttpOnly(true);
            cookie.setPath("/");
            response.addCookie(cookie);
            return true;
        }
        return false;
    }

    @Override
    public boolean remove(HttpServletResponse response) {
        if (!response.isCommitted()) {
            response.addCookie(new Cookie(this.cookieName, null));
        }
        return false;
    }
}
