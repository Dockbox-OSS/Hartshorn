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

package test.org.dockbox.hartshorn.web.route.support;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.assertj.core.api.Assertions;
import org.dockbox.hartshorn.inject.annotations.Inject;
import org.dockbox.hartshorn.inject.scope.DirectScopeKey;
import org.dockbox.hartshorn.launchpad.ApplicationContext;
import org.dockbox.hartshorn.launchpad.configuration.LaunchpadSharedComponentConfiguration;
import org.dockbox.hartshorn.test.HartshornAssertions;
import org.dockbox.hartshorn.test.annotations.TestComponents;
import org.dockbox.hartshorn.test.junit.HartshornIntegrationTest;
import org.dockbox.hartshorn.util.introspect.Introspector;
import org.dockbox.hartshorn.util.introspect.view.MethodView;
import org.dockbox.hartshorn.web.GetRoute;
import org.dockbox.hartshorn.web.UseWebServer;
import org.dockbox.hartshorn.web.WebRequestScope;
import org.dockbox.hartshorn.web.message.RequestAttributes;
import org.dockbox.hartshorn.web.response.ResponseHandler;
import org.dockbox.hartshorn.web.route.support.RouterMethodRequestHandler;
import org.dockbox.hartshorn.web.session.WebSessionConfiguration;
import org.dockbox.hartshorn.web.session.WebSessionContext;
import org.dockbox.hartshorn.web.session.WebSessionScope;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import static org.mockito.Mockito.mock;

@HartshornIntegrationTest(includeBasePackages = false, includeEnvironmentTypeResources = false)
@TestComponents({WebSessionConfiguration.class, LaunchpadSharedComponentConfiguration.class})
@UseWebServer
public class WebRequestScopeTests {

    @Inject
    private ApplicationContext application;

    @Inject
    private Introspector introspector;

    @Test
    void routeReceivesBothScopesAndTheirBindings() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        this.application
                .bind(HttpServletRequest.class)
                .installTo(DirectScopeKey.of(WebRequestScope.class))
                .singleton(request);
        this.application
                .bind(HttpServletResponse.class)
                .installTo(DirectScopeKey.of(WebRequestScope.class))
                .singleton(response);

        WebSessionContext context = mock(WebSessionContext.class);
        Mockito.when(request.getAttribute(RequestAttributes.REQUEST_SESSION)).thenReturn(context);
        this.application
                .bind(WebSessionContext.class)
                .installTo(DirectScopeKey.of(WebSessionScope.class))
                .singleton(context);

        MethodView<TestRouter, ?> method = this.introspector
                .introspect(TestRouter.class)
                .methods()
                .annotatedWith(GetRoute.class)
                .getFirst();
        ResponseHandler handler = mock(ResponseHandler.class);
        new RouterMethodRequestHandler<>(
                        this.application,
                        null,
                        handler,
                        method,
                        List.of(new WebSessionConfiguration().sessionScopeCustomizer()))
                .handle(request, response);
        Mockito.verify(handler).handleResponse(request, response, context);
        Mockito.verifyNoInteractions(context);
    }

    public static class TestRouter {

        @GetRoute("/test")
        public WebSessionContext route(
                WebRequestScope requestScope,
                WebSessionScope sessionScope,
                HttpServletRequest request,
                WebSessionContext context) {
            HartshornAssertions.assertThat(sessionScope.parent()).value().isSameAs(requestScope);
            Assertions.assertThat(requestScope.request()).isSameAs(request);
            Assertions.assertThat(sessionScope.sessionContext()).isSameAs(context);
            return context;
        }
    }
}
