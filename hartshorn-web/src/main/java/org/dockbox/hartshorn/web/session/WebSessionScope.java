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

import org.dockbox.hartshorn.inject.scope.AbstractScope;
import org.dockbox.hartshorn.inject.scope.DirectScopeKey;
import org.dockbox.hartshorn.inject.scope.ScopeKey;
import org.dockbox.hartshorn.sessions.Session;
import org.dockbox.hartshorn.web.WebRequestScope;

public class WebSessionScope extends AbstractScope {

    private final WebSessionContext sessionContext;

    public WebSessionScope(WebRequestScope parent, WebSessionContext sessionContext) {
        super(parent);
        this.sessionContext = sessionContext;
    }

    public Session session() {
        return this.sessionContext.find().orNull();
    }

    public WebSessionContext sessionContext() {
        return this.sessionContext;
    }

    @Override
    public ScopeKey installableScopeType() {
        return DirectScopeKey.of(WebSessionScope.class);
    }
}
