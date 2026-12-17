package org.dockbox.hartshorn.inject.scope;

import org.dockbox.hartshorn.context.DefaultContext;
import org.dockbox.hartshorn.util.option.Option;

public abstract class AbstractContextScope extends DefaultContext implements Scope {

    private final Scope parent;

    public AbstractContextScope(Scope parent) {
        this.parent = parent;
    }

    @Override
    public Option<Scope> parent() {
        return Option.of(this.parent);
    }
}
