package dev.omatheusmesmo.maven.notifications;

public record Notification(NotificationKind kind, String title, String body) {
}
