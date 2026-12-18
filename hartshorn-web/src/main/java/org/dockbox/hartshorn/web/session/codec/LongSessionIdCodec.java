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
import org.dockbox.hartshorn.sessions.id.LongSessionId;
import org.dockbox.hartshorn.util.option.Option;

import java.security.SecureRandom;

/**
 * Codec for {@link LongSessionId}, providing a secure random number generator for session ID generation. Number
 * generation is performed using the provided {@link SecureRandom}, and as such can only guarantee uniqueness if the
 * provided random number generator is cryptographically secure.
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
public class LongSessionIdCodec implements SessionIdCodec<LongSessionId> {

    private final SecureRandom random;

    public LongSessionIdCodec(SecureRandom random) {
        this.random = random;
    }

    @Override
    public SessionIdGenerationStrategy generationStrategy() {
        return () -> new LongSessionId(this.random.nextLong());
    }

    @Override
    public String encode(SessionId sessionId) {
        if (sessionId instanceof LongSessionId(long id)) {
            return String.valueOf(id);
        }
        return null;
    }

    @Override
    public Option<LongSessionId> decode(String encoded) {
        try {
            long id = Long.parseLong(encoded);
            return Option.of(new LongSessionId(id));
        }
        catch (NumberFormatException e) {
            return Option.empty();
        }
    }
}
