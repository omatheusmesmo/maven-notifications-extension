package dev.omatheusmesmo.maven.notifications;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class NotificationDispatcher {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationDispatcher.class);

    private final Duration deadline;

    public NotificationDispatcher(Duration deadline) {
        this.deadline = deadline;
    }

    /** Delivers on a daemon thread and waits at most until the deadline. It never propagates a delivery failure. */
    public void dispatch(Notifier notifier, Notification notification) {
        Thread delivery = new Thread(() -> deliver(notifier, notification), "maven-notification");
        delivery.setDaemon(true);
        delivery.start();
        try {
            TimeUnit.NANOSECONDS.timedJoin(delivery, deadline.toNanos());
            if (delivery.isAlive()) {
                LOGGER.debug("Notification still pending after {}", deadline);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void deliver(Notifier notifier, Notification notification) {
        try {
            notifier.send(notification);
        } catch (Throwable e) {
            LOGGER.debug("Notification failed", e);
        }
    }
}
