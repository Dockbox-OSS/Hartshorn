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

package org.dockbox.hartshorn.inject.introspect;

import org.dockbox.hartshorn.context.Context;
import org.dockbox.hartshorn.inject.InjectorConfiguration;
import org.dockbox.hartshorn.inject.populate.InjectContextParameterResolver;
import org.dockbox.hartshorn.inject.targets.RequireInjectionPointRule;
import org.dockbox.hartshorn.util.introspect.util.ParameterLoaderRule;

/**
 * Adapter for {@link InjectContextParameterResolver} and {@link ParameterLoaderRule}.
 *
 * @since 0.4.13
 *
 * @author Guus Lieben
 */
public class ContextParameterLoaderRule extends InjectParameterResolverParameterLoaderRule {

    public ContextParameterLoaderRule(Context sourceContext, RequireInjectionPointRule requireRule) {
        super(new InjectContextParameterResolver(sourceContext), requireRule);
    }
}
