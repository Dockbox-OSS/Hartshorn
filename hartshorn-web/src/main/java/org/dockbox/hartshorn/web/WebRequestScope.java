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

package org.dockbox.hartshorn.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.dockbox.hartshorn.inject.scope.AbstractScope;
import org.dockbox.hartshorn.inject.scope.DirectScopeKey;
import org.dockbox.hartshorn.inject.scope.Scope;
import org.dockbox.hartshorn.inject.scope.ScopeKey;

/**
 * A scope representing a web request and its corresponding response.
 *
 * @author Guus Lieben
 *
 * @since 0.8.0
 */
public final class WebRequestScope extends AbstractScope {

    private final HttpServletRequest request;
    private final HttpServletResponse response;

    /**
     * TODO: Document
     * @param request  The web request.
     * @param response The web response.
     */
    public WebRequestScope(Scope parent, HttpServletRequest request, HttpServletResponse response) {
        super(parent);
        this.request = request;
        this.response = response;
    }

    @Override
    public ScopeKey installableScopeType() {
        return DirectScopeKey.of(WebRequestScope.class);
    }

    public HttpServletRequest request() {
        return request;
    }

    public HttpServletResponse response() {
        return response;
    }
}
