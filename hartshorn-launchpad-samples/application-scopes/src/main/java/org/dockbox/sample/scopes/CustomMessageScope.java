package org.dockbox.sample.scopes;

import org.dockbox.hartshorn.inject.scope.AbstractScope;
import org.dockbox.hartshorn.inject.scope.DirectScopeKey;
import org.dockbox.hartshorn.inject.scope.Scope;
import org.dockbox.hartshorn.inject.scope.ScopeKey;

public final class CustomMessageScope extends AbstractScope {

    private final String target;

    public CustomMessageScope(Scope parent, String target) {
        super(parent);
        this.target = target;
    }

    @Override
    public ScopeKey installableScopeType() {
        return DirectScopeKey.of(CustomMessageScope.class);
    }

    public String target() {
        return target;
    }
}
