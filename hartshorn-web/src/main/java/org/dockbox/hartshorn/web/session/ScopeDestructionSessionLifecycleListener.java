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

import org.dockbox.hartshorn.launchpad.ApplicationContext;
import org.dockbox.hartshorn.sessions.Session;
import org.dockbox.hartshorn.sessions.SessionLifecycleListener;
import org.dockbox.hartshorn.util.stream.StreamGatherers;

/**
 * A {@link SessionLifecycleListener} that destroys the {@link WebSessionScope} when the session is invalidated.
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
class ScopeDestructionSessionLifecycleListener implements SessionLifecycleListener {

    private final ApplicationContext applicationContext;

    public ScopeDestructionSessionLifecycleListener(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    @Override
    public void onSessionInvalidated(Session session) {
        // Can always destroy the scope, as it is not used anymore. Session rotation does not invalidate it, as the key
        // changes while the session is still valid.
        applicationContext.defaultProvider().scopes().stream()
                .gather(StreamGatherers.filterByType(WebSessionScope.class))
                // .session() always returns the active session in the context, so rotated sessions are supported as
                // long as the invalidated session is the active session (which should always be the case if the backing
                // implementation is correctly implemented).
                .filter(scope -> scope.session() == session)
                .forEach(scope -> applicationContext.defaultProvider().destroyScope(scope));
    }
}
