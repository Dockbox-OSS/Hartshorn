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
import org.dockbox.hartshorn.util.option.Option;

/**
 * Codec for {@link SessionId}, providing a mechanism for encoding and decoding session IDs. Implementations of this
 * interface must provide the {@link SessionIdGenerationStrategy} that determines how session IDs are generated, and
 * methods for encoding and decoding session IDs.
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 *
 * @param <T> The type of {@link SessionId} that this codec can encode and decode.
 */
public interface SessionIdCodec<T extends SessionId> {

    /**
     * Returns the {@link SessionIdGenerationStrategy} that determines how session IDs are generated.
     *
     * @return The {@link SessionIdGenerationStrategy} that determines how session IDs are generated.
     */
    SessionIdGenerationStrategy generationStrategy();

    /**
     * Encodes the provided {@link SessionId} into a string representation. If this codec doesn't support the given
     * {@link SessionId}, it should return {@code null}.
     *
     * @param sessionId The {@link SessionId} to encode.
     * @return The encoded string representation of the {@link SessionId}.
     */
    String encode(SessionId sessionId);

    /**
     * Decodes the provided string representation into a {@link SessionId}. If this codec doesn't support the given
     * string representation, it should return {@link Option#empty()}.
     *
     * @param encoded The string representation of the {@link SessionId} to decode.
     * @return The decoded {@link SessionId}.
     */
    Option<T> decode(String encoded);
}
