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
