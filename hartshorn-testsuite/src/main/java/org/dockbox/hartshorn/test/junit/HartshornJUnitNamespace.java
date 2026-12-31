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

package org.dockbox.hartshorn.test.junit;

import java.util.ArrayList;
import java.util.List;
import org.dockbox.hartshorn.inject.InjectionCapableApplication;
import org.dockbox.hartshorn.test.junit.cleanup.HartshornCleanupCallback;
import org.dockbox.hartshorn.util.option.Option;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ExtensionContext.Namespace;
import org.junit.jupiter.api.extension.ExtensionContext.Store;

class HartshornJUnitNamespace {

    static final Namespace NAMESPACE = Namespace.create(HartshornJUnitNamespace.class);

    private static final String APPLICATION = "application";

    static Store store(ExtensionContext context) {
        return context.getStore(NAMESPACE);
    }

    static InjectionCapableApplication application(ExtensionContext context) {
        InjectionCapableApplication application = store(context).get(APPLICATION, InjectionCapableApplication.class);
        if (application == null) {
            throw new IllegalStateException("No application found in the extension context");
        }
        return application;
    }

    static Option<InjectionCapableApplication> applicationIfPresent(ExtensionContext context) {
        InjectionCapableApplication application = store(context).get(APPLICATION, InjectionCapableApplication.class);
        return Option.of(application);
    }

    static void application(ExtensionContext context, InjectionCapableApplication application) {
        store(context).put(APPLICATION, application);
    }

    static Option<InjectionCapableApplication> removeOwnedApplication(ExtensionContext context) {
        // Unlike get(), remove() only considers the current store, never an ancestor.
        return Option.of(store(context).remove(APPLICATION, InjectionCapableApplication.class));
    }

    private record CleanupCallbacks(List<HartshornCleanupCallback> callbacks) {}

    static List<HartshornCleanupCallback> collectCleanupCallbacks(ExtensionContext context) {
        CleanupCallbacks callbacks = store(context).remove(context.getUniqueId(), CleanupCallbacks.class);
        return callbacks == null ? List.of() : callbacks.callbacks();
    }

    static void registerCleanupCallback(HartshornCleanupCallback callback, ExtensionContext context) {
        // Include the lifecycle ID so a method cannot append to the class's callback list.
        List<HartshornCleanupCallback> callbacks = store(context)
                .computeIfAbsent(
                        context.getUniqueId(), _ -> new CleanupCallbacks(new ArrayList<>()), CleanupCallbacks.class)
                .callbacks();
        if (!callbacks.contains(callback)) {
            callbacks.add(callback);
        }
    }
}
