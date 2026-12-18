package org.dockbox.hartshorn.web.filter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public interface RequestLoggingCustomizer {

    void customizeInbound(HttpServletRequest request, RequestLogProperties properties);

    void customizeOutbound(HttpServletRequest request, HttpServletResponse response, RequestLogProperties properties);

    static Builder builder() {
        return new Builder();
    }

    class Builder {

        public interface InboundCustomizer {
            void customize(HttpServletRequest request, RequestLogProperties properties);
        }

        public interface OutboundCustomizer {
            void customize(HttpServletRequest request, HttpServletResponse response, RequestLogProperties properties);
        }

        private InboundCustomizer inboundCustomizer;
        private OutboundCustomizer outboundCustomizer;

        public Builder inboundCustomizer(InboundCustomizer inboundCustomizer) {
            this.inboundCustomizer = inboundCustomizer;
            return this;
        }

        public Builder outboundCustomizer(OutboundCustomizer outboundCustomizer) {
            this.outboundCustomizer = outboundCustomizer;
            return this;
        }

        public RequestLoggingCustomizer build() {
            return new RequestLoggingCustomizer() {
                @Override
                public void customizeInbound(HttpServletRequest request, RequestLogProperties properties) {
                    if (inboundCustomizer != null) {
                        inboundCustomizer.customize(request, properties);
                    }
                }

                @Override
                public void customizeOutbound(HttpServletRequest request, HttpServletResponse response, RequestLogProperties properties) {
                    if (outboundCustomizer != null) {
                        outboundCustomizer.customize(request, response, properties);
                    }
                }
            };
        }
    }
}
