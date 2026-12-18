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

package org.dockbox.hartshorn.web.message;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.dockbox.hartshorn.util.option.Option;
import org.dockbox.hartshorn.web.session.WebSessionContext;

/**
 * Utility class describing common attributes of {@link HttpServletRequest servlet requests} within
 * Hartshorn Web.
 *
 * @since 0.7.0
 *
 * @author Guus Lieben
 */
public class RequestAttributes {

    public static final String REQUEST_PATH_PARAMETERS = "hartshorn.web.request.path.parameters";
    public static final String REQUEST_SESSION = "hartshorn.web.request.session";

    /**
     * Collects any path parameters defined for the given request. If the attribute was not set, an
     * empty {@link Map} is returned instead.
     *
     * @param request the request to collect path parameters from
     * @return any defined path parameters, or an empty {@link Map} if none were defined
     */
    public static Map<String, String> pathParameters(HttpServletRequest request) {
        Object attribute = request.getAttribute(REQUEST_PATH_PARAMETERS);
        if (attribute instanceof Map<?, ?> params) {
            @SuppressWarnings("unchecked")
            Map<String, String> stringParams = (Map<String, String>) params;
            return stringParams;
        }
        return Map.of();
    }

    /**
     * Resolves the {@link WebSessionContext} for the given request.
     *
     * @param request the request to resolve the session context for
     * @return the session context
     */
    public static WebSessionContext sessionContext(HttpServletRequest request) {
        return Option.of(request.getAttribute(REQUEST_SESSION))
                .ofType(WebSessionContext.class)
                .orElseThrow(() ->
                        new IllegalStateException("No session found for request, was it not attached in filter?"));
    }
}
