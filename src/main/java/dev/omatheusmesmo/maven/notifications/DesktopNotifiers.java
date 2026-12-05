package dev.omatheusmesmo.maven.notifications;

import java.util.Locale;
import java.util.Optional;

public final class DesktopNotifiers {

    private DesktopNotifiers() {
    }

    public static Optional<Notifier> forOperatingSystem(String name, CommandRunner runner, boolean sound) {
        String system = name.toLowerCase(Locale.ROOT);
        if (system.startsWith("linux")) {
            return Optional.of(new LinuxNotifier(runner, sound));
        }
        if (system.startsWith("mac")) {
            return Optional.of(new MacNotifier(runner, sound));
        }
        if (system.startsWith("windows")) {
            return Optional.of(new WindowsNotifier(runner, sound));
        }
        return Optional.empty();
    }
}
