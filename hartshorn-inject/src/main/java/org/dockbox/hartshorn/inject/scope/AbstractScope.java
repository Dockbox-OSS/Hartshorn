package org.dockbox.hartshorn.inject.scope;

import org.dockbox.hartshorn.util.option.Option;

public abstract class AbstractScope implements Scope {

    private final Scope parent;

    public AbstractScope(Scope parent) {
        this.parent = parent;
    }

    @Override
    public Option<Scope> parent() {
        return Option.of(this.parent);
    }
}
