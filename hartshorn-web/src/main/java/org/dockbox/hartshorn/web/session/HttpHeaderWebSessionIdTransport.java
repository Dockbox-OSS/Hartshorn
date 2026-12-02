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
import org.dockbox.hartshorn.sessions.SessionId;
import org.dockbox.hartshorn.util.option.Option;
import org.dockbox.hartshorn.web.session.codec.SessionIdCodec;

import java.util.function.Predicate;

public class HttpHeaderWebSessionIdTransport implements WebSessionIdTransport {

    private final String headerName;
    private final SessionIdCodec<?> codec;

    public HttpHeaderWebSessionIdTransport(String headerName, SessionIdCodec<?> codec) {
        this.headerName = headerName;
        this.codec = codec;
    }

    @Override
    public Option<SessionId> find(HttpServletRequest request) {
        return Option.of(request.getHeader(this.headerName))
                .filter(Predicate.not(String::isBlank))
                .flatMap(this.codec::decode)
                .ofType(SessionId.class);
    }

    @Override
    public boolean write(SessionId sessionId, HttpServletResponse response) {
        String header = this.codec.encode(sessionId);
        if (header != null) {
            response.setHeader(this.headerName, header);
            return true;
        }
        return false;
    }

    @Override
    public boolean remove(HttpServletResponse response) {
        if (!response.isCommitted() && response.containsHeader(this.headerName)) {
            response.setHeader(this.headerName, null);
            return true;
        }
        return false;
    }
}
