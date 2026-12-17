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
