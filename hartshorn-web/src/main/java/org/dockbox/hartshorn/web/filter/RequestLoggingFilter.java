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

package org.dockbox.hartshorn.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.dockbox.hartshorn.reporting.DiagnosticsPropertyCollector;
import org.dockbox.hartshorn.reporting.Reportable;
import org.dockbox.hartshorn.util.Timer;
import org.dockbox.hartshorn.util.option.Option;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;

import java.io.IOException;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;

/**
 * A request filter that logs incoming requests and outgoing responses.
 *
 * @since 0.7.0
 *
 * @author Guus Lieben
 */
public class RequestLoggingFilter extends HttpFilter implements Reportable {

    private final boolean includeClientInfo;
    private final boolean includeQueryString;
    private final boolean includeContentType;
    private final boolean includeResponse;
    private final boolean includeDuration;
    private final Logger logger;
    private final Set<RequestLoggingCustomizer> customizers;

    private RequestLoggingFilter(
            boolean includeClientInfo,
            boolean includeQueryString,
            boolean includeContentType,
            boolean includeResponse,
            boolean includeDuration,
            Logger logger,
            Set<RequestLoggingCustomizer> customizers) {
        this.includeClientInfo = includeClientInfo;
        this.includeQueryString = includeQueryString;
        this.includeContentType = includeContentType;
        this.includeResponse = includeResponse;
        this.includeDuration = includeDuration;
        this.logger = logger;
        this.customizers = customizers;
    }

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        this.logInboundRequest(request);
        Timer timer = Timer.start();
        chain.doFilter(request, response);
        Duration duration = timer.stop();
        if (this.includeResponse) {
            this.logOutboundRequest(request, response, duration);
        }
    }

    private void logInboundRequest(HttpServletRequest request) {
        StringBuilder logMessage = new StringBuilder("Incoming request: ")
                .append(request.getMethod())
                .append(" ")
                .append(request.getRequestURI());

        if (this.includeQueryString && !request.getQueryString().isEmpty()) {
            logMessage.append("?").append(request.getQueryString());
        }
        if (this.includeContentType) {
            Option.of(request.getHeader("Content-Type"))
                    .peek(contentType -> logMessage
                            .append(" [Content-Type: ")
                            .append(contentType)
                            .append("]"));
        }
        if (this.includeClientInfo) {
            logMessage
                    .append(" from ")
                    .append(request.getRemoteAddr())
                    .append(":")
                    .append(request.getRemotePort());
        }

        RequestLogProperties requestProperties = createRequestProperties(logMessage);
        this.customizers.forEach(customizer -> customizer.customizeInbound(request, requestProperties));

        this.logger.info(logMessage.toString());
    }

    private void logOutboundRequest(HttpServletRequest request, HttpServletResponse response, Duration duration) {
        StringBuilder logMessage = new StringBuilder("Outgoing response: ")
                .append(request.getMethod())
                .append(" ")
                .append(request.getRequestURI())
                .append(" -> ")
                .append(response.getStatus());

        if (this.includeContentType) {
            Option.of(response.getHeader("Content-Type"))
                    .peek(contentType -> logMessage
                            .append(" [Content-Type: ")
                            .append(contentType)
                            .append("]"));
        }
        if (this.includeDuration) {
            logMessage.append(" [Duration: ").append(duration.toMillis()).append(" ms]");
        }
        RequestLogProperties requestProperties = createRequestProperties(logMessage);
        this.customizers.forEach(customizer -> customizer.customizeOutbound(request, response, requestProperties));
        this.logger.info(logMessage.toString());
    }

    private @NonNull RequestLogProperties createRequestProperties(StringBuilder logMessage) {
        return new RequestLogProperties() {
            @Override
            public RequestLogProperties property(String name, String value) {
                logMessage.append(" [").append(name).append(": ").append(value).append("]");
                return this;
            }
        };
    }

    /**
     * Creates a new builder for a {@link RequestLoggingFilter}.
     *
     * @return A new builder instance.
     */
    public static Builder builder() {
        return new Builder();
    }

    @Override
    public void report(DiagnosticsPropertyCollector collector) {
        collector.property("includeClientInfo").writeBoolean(this.includeClientInfo);
        collector.property("includeQueryString").writeBoolean(this.includeQueryString);
        collector.property("includeContentType").writeBoolean(this.includeContentType);
        collector.property("includeResponse").writeBoolean(this.includeResponse);
        collector.property("includeDuration").writeBoolean(this.includeDuration);
    }

    /**
     * A builder for creating instances of {@link RequestLoggingFilter} with custom configurations.
     *
     * @since 0.7.0
     *
     * @author Guus Lieben
     */
    public static class Builder {

        private final Set<RequestLoggingCustomizer> customizers = new HashSet<>();

        private boolean includeClientInfo = true;
        private boolean includeQueryString = false;
        private boolean includeContentType = true;
        private boolean includeResponse = true;
        private boolean includeDuration = false;

        /**
         * Sets whether to include the client remote address and port in the log messages.
         *
         * @param includeClientInfo Whether to include client information.
         * @return The builder instance.
         */
        public Builder includeClientInfo(boolean includeClientInfo) {
            this.includeClientInfo = includeClientInfo;
            return this;
        }

        /**
         * Sets whether to include the query string in the log messages.
         *
         * @param includeQueryString Whether to include the query string.
         * @return The builder instance.
         */
        public Builder includeQueryString(boolean includeQueryString) {
            this.includeQueryString = includeQueryString;
            return this;
        }

        /**
         * Sets whether to include the content type for both requests and responses in the log
         * messages.
         *
         * @param includeContentType Whether to include the content type.
         * @return The builder instance.
         */
        public Builder includeContentType(boolean includeContentType) {
            this.includeContentType = includeContentType;
            return this;
        }

        /**
         * Sets whether to log outgoing responses.
         *
         * @param includeResponse Whether to include response logging.
         * @return The builder instance.
         */
        public Builder includeResponse(boolean includeResponse) {
            this.includeResponse = includeResponse;
            return this;
        }

        /**
         * Sets whether to include the duration of request processing in the log messages.
         *
         * @param includeDuration Whether to include duration information.
         * @return The builder instance.
         */
        public Builder includeDuration(boolean includeDuration) {
            this.includeDuration = includeDuration;
            return this;
        }

        /**
         * Adds the given customizer to the request logging.
         *
         * @param customizer The customizer to add.
         * @return The builder instance.
         */
        public Builder customizer(RequestLoggingCustomizer customizer) {
            this.customizers.add(customizer);
            return this;
        }

        /**
         * Builds the {@link RequestLoggingFilter} with the configured options.
         *
         * @param logger The logger to use for logging messages.
         * @return A new instance of {@link RequestLoggingFilter}.
         */
        public RequestLoggingFilter build(Logger logger) {
            return new RequestLoggingFilter(
                    this.includeClientInfo,
                    this.includeQueryString,
                    this.includeContentType,
                    this.includeResponse,
                    this.includeDuration,
                    logger,
                    this.customizers);
        }
    }
}
