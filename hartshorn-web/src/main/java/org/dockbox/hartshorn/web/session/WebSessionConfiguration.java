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

import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import org.dockbox.hartshorn.inject.InjectorEnvironment;
import org.dockbox.hartshorn.inject.annotations.*;
import org.dockbox.hartshorn.inject.annotations.configuration.Configuration;
import org.dockbox.hartshorn.inject.annotations.configuration.Prototype;
import org.dockbox.hartshorn.inject.annotations.configuration.Scoped;
import org.dockbox.hartshorn.inject.annotations.configuration.Singleton;
import org.dockbox.hartshorn.inject.collection.ComponentCollection;
import org.dockbox.hartshorn.inject.condition.support.RequiresAbsentBinding;
import org.dockbox.hartshorn.inject.condition.support.RequiresClass;
import org.dockbox.hartshorn.inject.condition.support.RequiresProperty;
import org.dockbox.hartshorn.inject.targets.InjectionPoint;
import org.dockbox.hartshorn.launchpad.ApplicationContext;
import org.dockbox.hartshorn.launchpad.annotations.LoggerMeta;
import org.dockbox.hartshorn.launchpad.condition.RequiresActivator;
import org.dockbox.hartshorn.launchpad.lifecycle.LifecycleObserver;
import org.dockbox.hartshorn.sessions.*;
import org.dockbox.hartshorn.sessions.expiration.AbsoluteSessionExpirationPolicy;
import org.dockbox.hartshorn.sessions.expiration.IdleSessionExpirationPolicy;
import org.dockbox.hartshorn.web.UseWebServer;
import org.dockbox.hartshorn.web.WebRequestScope;
import org.dockbox.hartshorn.web.filter.RequestLoggingCustomizer;
import org.dockbox.hartshorn.web.message.RequestAttributes;
import org.dockbox.hartshorn.web.route.RouterMethodScopeCustomizer;
import org.dockbox.hartshorn.web.session.codec.LongSessionIdCodec;
import org.dockbox.hartshorn.web.session.codec.SessionIdCodec;
import org.dockbox.hartshorn.web.session.codec.UUIDSessionIdCodec;
import org.slf4j.Logger;
import org.slf4j.event.Level;

import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;

@Configuration
@RequiresActivator(UseWebServer.class)
public class WebSessionConfiguration {

    private static final String SESSION_ID_SECURE_RANDOM = "hartshorn.web.session.secure-random";

    @Singleton
    @SupportPriority
    @RequiresProperty(name = "hartshorn.web.session.codec", withValue = "long")
    public SessionIdCodec<?> longSessionIdCodec(
            @Named(SESSION_ID_SECURE_RANDOM) SecureRandom secureRandom
    ) {
        return new LongSessionIdCodec(secureRandom);
    }

    @Singleton
    @SupportPriority
    @RequiresProperty(name = "hartshorn.web.session.codec", withValue = "uuid", matchIfMissing = true)
    public SessionIdCodec<?> uuidSessionIdCodec() {
        return new UUIDSessionIdCodec();
    }

    /**
     * Header-based session ID transport. Defaults to the {@code X-Session-Id} header. Supports any given codec.
     *
     * @param codec the session ID codec to use
     * @param headerName the name of the header to use for session ID transport
     * @return the session ID transport
     */
    @Singleton
    @SupportPriority
    @RequiresProperty(name = "hartshorn.web.session.transport", withValue = "header", matchIfMissing = true)
    public WebSessionIdTransport headerSessionIdTransport(
            SessionIdCodec<?> codec,
            @PropertyValue(name = "hartshorn.web.session.header", defaultValue = "X-Session-Id") String headerName,
            @PropertyValue(name = "hartshorn.web.session.expiration.header", defaultValue = "X-Session-Expiration") String expirationHeaderName
    ) {
        return new HttpHeaderWebSessionIdTransport(headerName, expirationHeaderName, codec);
    }

    /**
     * Cookie-based session ID transport. Defaults to the {@code X-Session-Id} cookie. Supports any given codec.
     *
     * @param codec the session ID codec to use
     * @param cookieName the name of the cookie to use for session ID transport
     * @return the session ID transport
     */
    @Singleton
    @SupportPriority
    @RequiresProperty(name = "hartshorn.web.session.transport", withValue = "cookie")
    public WebSessionIdTransport cookieSessionIdTransport(
            SessionIdCodec<?> codec,
            @PropertyValue(name = "hartshorn.web.session.cookie.name", defaultValue = "X-Session-Id") String cookieName
    ) {
        return new CookieWebSessionIdTransport(cookieName, codec);
    }
    @Singleton
    @SupportPriority
    public SessionManager sessionManager (
            SessionRepository repository,
            SessionFactory factory,
            SessionIdCodec<?> codec,
            SessionExpirationPolicy expirationPolicy,
            Clock clock,
            @Fuzzy ComponentCollection<SessionLifecycleListener> listeners
    ) {
        StandardSessionManager manager = new StandardSessionManager(repository, factory, codec.generationStrategy(), expirationPolicy, clock);
        listeners.forEach(manager::addListener);
        return manager;
    }

    @Singleton
    @CompositeMember
    public SessionLifecycleListener sessionScopeCleanup(ApplicationContext applicationContext) {
        return new ScopeDestructionSessionLifecycleListener(applicationContext);
    }

    /**
     * Session lifecycle listener to log lifecycle events. Disabled by default, but can be enabled for additional
     * tracing.
     *
     * @param level the logging level to use
     * @return the session lifecycle listener
     */
    @Singleton
    @CompositeMember
    @RequiresProperty(name = "hartshorn.web.session.lifecycle.logging.enabled", withValue = "true")
    public SessionLifecycleListener sessionLifecycleLogging(
            @PropertyValue(name = "hartshorn.web.session.lifecycle.logging.level", defaultValue = "debug")
            Level level
    ) {
        return new SessionLifecycleLoggingListener(level);
    }
    @Singleton
    @SupportPriority
    @RequiresAbsentBinding(SessionRepository.class)
    public SessionRepository sessionRepository() {
        return new InMemorySessionRepository();
    }

    @Singleton
    @SupportPriority
    public SessionFactory sessionFactory() {
        return new StandardSessionFactory();
    }

    @Singleton(lazy = true)
    @Named(SESSION_ID_SECURE_RANDOM)
    @SupportPriority
    @RequiresAbsentBinding(value = SecureRandom.class, name = SESSION_ID_SECURE_RANDOM)
    public SecureRandom secureRandom(
            @PropertyValue(name = "hartshorn.web.session.id.strategy.secure-random.algorithm", defaultValue = "SHA1PRNG") String algorithm
    ) throws NoSuchAlgorithmException {
        return SecureRandom.getInstance(algorithm);
    }

    @Singleton
    @SupportPriority
    @RequiresProperty(name = "hartshorn.web.session.expiration.policy", withValue = "idle", matchIfMissing = true)
    public SessionExpirationPolicy idleSessionExpirationPolicy(
            @PropertyValue(name = "hartshorn.web.session.expiration.timeout", defaultValue = "30m") Duration idleTimeout
    ) {
        return new IdleSessionExpirationPolicy(idleTimeout);
    }

    @Singleton
    @SupportPriority
    @RequiresProperty(name = "hartshorn.web.session.expiration.policy", withValue = "absolute")
    public SessionExpirationPolicy absoluteSessionExpirationPolicy(
            @PropertyValue(name = "hartshorn.web.session.expiration.timeout", defaultValue = "30m") Duration absoluteTimeout
    ) {
        return new AbsoluteSessionExpirationPolicy(absoluteTimeout);
    }

    @Singleton
    @SupportPriority
    @RequiresAbsentBinding(Clock.class)
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Singleton
    @CompositeMember
    public Filter sessionFilter(SessionManager sessionManager, WebSessionIdTransport transport) {
        return new WebSessionFilter(sessionManager, transport);
    }

    /**
     * Customizer to attach the session ID to request logging, for additional tracing.
     *
     * @param transport the transport used to find the session ID
     * @param codec the codec used to encode the session ID
     * @return the request logging customizer
     */
    @Singleton
    @CompositeMember
    public RequestLoggingCustomizer requestLoggingCustomizer(WebSessionIdTransport transport, SessionIdCodec<?> codec) {
        return RequestLoggingCustomizer.builder()
                .inboundCustomizer((request, properties) -> {
                    // At this point the session context has not yet been initialized, so we cannot access it. Instead, we
                    // can use the transport to find the session ID.
                    transport.find(request)
                            .map(codec::encode)
                            .peek(sessionId -> properties.property("session", sessionId));
                })
                .outboundCustomizer((request, _, properties) -> {
                    // Session context mirrors to the response, but keeps a direct reference, so we can save a lookup step.
                    RequestAttributes.sessionContext(request)
                            .find()
                            .map(session -> properties.property("session", codec.encode(session.id())));
                })
                .build();
    }

    /**
     * Customizer to attach the session scope to the request if a session context is present.
     *
     * @return a router method customizer attaching the session scope
     */
    @Singleton
    @CompositeMember
    public RouterMethodScopeCustomizer sessionScopeCustomizer() {
        return (requestScope, current) -> {
            // Worst-case scenario, there is no session in the context, in which case the session scope remains empty
            // and is never attached to the orchestrator.
            if (requestScope.request().getAttribute(RequestAttributes.REQUEST_SESSION) instanceof WebSessionContext context) {
                return new WebSessionScope(requestScope, context);
            }
            return current;
        };
    }
    @Prototype
    @Scoped(WebRequestScope.class)
    @SupportPriority
    public WebSessionContext webSessionContext(HttpServletRequest request) {
        return RequestAttributes.sessionContext(request);
    }

    @Prototype
    @Scoped(WebSessionScope.class)
    @SupportPriority
    public Session webSession(
            WebSessionContext context,
            InjectorEnvironment environment,
            @Required(false) InjectionPoint injectionPoint
    ) {
        if (injectionPoint != null && environment.requireInjectionPointRule().isRequired(injectionPoint)) {
            return context.require();
        }
        else {
            return context.find().orNull();
        }
    }

    /**
     * Scheduler to automatically clean up dangling expired sessions. When disabled it should be noted that dangling
     * sessions will require manual cleanup.
     *
     * @param manager the session manager
     * @param interval the interval at which to clean up sessions
     * @param logger the logger to use for logging
     * @param codec the codec to use for encoding and decoding session IDs
     * @return the session cleanup scheduler
     */
    @Singleton
    @CompositeMember
    @RequiresProperty(name = "hartshorn.web.session.cleanup.enabled", matchIfMissing = true)
    public LifecycleObserver sessionCleanupBootstrap(
            SessionManager manager,
            @PropertyValue(name = "hartshorn.web.session.cleanup.interval", defaultValue = "1m") Duration interval,
            @LoggerMeta(name = "hartshorn-session-cleanup") Logger logger,
            SessionIdCodec<?> codec
    ) {
        return new SessionCleanupScheduler(manager, codec, logger, interval);
    }
}
