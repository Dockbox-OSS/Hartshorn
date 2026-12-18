package org.dockbox.hartshorn.sessions;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.event.Level;

import java.time.Instant;

public class SessionLifecycleLoggingListener implements SessionLifecycleListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(SessionLifecycleLoggingListener.class);

    private final Level level;

    public SessionLifecycleLoggingListener(Level level) {
        this.level = level;
    }

    @Override
    public void onSessionCreated(Session session) {
        LOGGER.atLevel(this.level).setMessage("Session created: {}")
                        .addArgument(session.id())
                        .log();
    }

    @Override
    public void onSessionAccessed(Session session) {
        LOGGER.atLevel(this.level).setMessage("Session accessed: {}")
                        .addArgument(session.id())
                        .log();
    }

    @Override
    public void onSessionRotated(Session session, SessionId previousId) {
        LOGGER.atLevel(this.level).setMessage("Session rotated: {} -> {}")
                        .addArgument(previousId)
                        .addArgument(session.id())
                        .log();
    }

    @Override
    public void onSessionInvalidated(Session session) {
        LOGGER.atLevel(this.level).setMessage("Session invalidated: {}")
                        .addArgument(session.id())
                        .log();
    }

    @Override
    public void onSessionExpired(Session session) {
        LOGGER.atLevel(this.level).setMessage("Session expired: {}")
                        .addArgument(session.id())
                        .log();
    }

    @Override
    public void onSessionExpirationChanged(Session session, Instant previousExpiration) {
        Instant newExpiration = session.expiresAt().orNull();
        LOGGER.atLevel(this.level).setMessage("Session expiration changed: {} -> {}")
                        .addArgument(previousExpiration)
                        .addArgument(newExpiration)
                        .log();
    }
}
