package dev.omatheusmesmo.maven.notifications;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MacNotifier implements Notifier {

    private static final Logger LOGGER = LoggerFactory.getLogger(MacNotifier.class);
    private static final String DISPLAY = "display notification (item 2 of argv) with title (item 1 of argv)";

    private final CommandRunner runner;
    private final boolean sound;
    private final Path systemSounds;
    private final BundledAssets bundled;

    public MacNotifier(CommandRunner runner, boolean sound, Path systemSounds, BundledAssets bundled) {
        this.runner = runner;
        this.sound = sound;
        this.systemSounds = systemSounds;
        this.bundled = bundled;
    }

    @Override
    public void send(Notification notification) {
        CommandResult result = runner.run(command(notification));
        if (result != CommandResult.SUCCEEDED) {
            LOGGER.debug("osascript did not deliver the notification: {}", result);
            if (sound) {
                playWithoutNotification(notification.kind());
            }
        }
    }

    private void playWithoutNotification(NotificationKind kind) {
        Optional.of(systemSounds.resolve(soundName(kind) + ".aiff"))
                .filter(Files::isRegularFile)
                .or(() -> bundled.sound(kind))
                .ifPresent(file -> runner.launch(List.of("afplay", file.toString()), Map.of()));
    }

    private static String soundName(NotificationKind kind) {
        return switch (kind) {
            case SUCCESS -> "Glass";
            case FAILURE -> "Basso";
            case SLOW -> "Funk";
        };
    }

    private List<String> command(Notification notification) {
        String display = sound ? DISPLAY + " sound name (item 3 of argv)" : DISPLAY;
        List<String> command = new ArrayList<>(List.of(
                "osascript",
                "-e", "on run argv",
                "-e", display,
                "-e", "end run",
                notification.title(),
                notification.body()));
        if (sound) {
            command.add(soundName(notification.kind()));
        }
        return command;
    }
}
