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

package org.dockbox.hartshorn.web.session.codec;

import org.dockbox.hartshorn.sessions.SessionId;
import org.dockbox.hartshorn.sessions.SessionIdGenerationStrategy;
import org.dockbox.hartshorn.sessions.id.UUIDSessionId;
import org.dockbox.hartshorn.util.option.Option;

import java.util.UUID;

/**
 * Codec for {@link UUIDSessionId}, generating new session IDs using {@link UUID#randomUUID()}.
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
public class UUIDSessionIdCodec implements SessionIdCodec<UUIDSessionId> {

    @Override
    public SessionIdGenerationStrategy generationStrategy() {
        return () -> new UUIDSessionId(UUID.randomUUID());
    }

    @Override
    public String encode(SessionId sessionId) {
        if (sessionId instanceof UUIDSessionId(UUID uuid)) {
            return uuid.toString();
        }
        return null;
    }

    @Override
    public Option<UUIDSessionId> decode(String encoded) {
        try {
            return Option.of(new UUIDSessionId(UUID.fromString(encoded)));
        }
        catch (IllegalArgumentException e) {
            return Option.empty();
        }
    }
}
