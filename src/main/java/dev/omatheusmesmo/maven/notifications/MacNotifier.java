package dev.omatheusmesmo.maven.notifications;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MacNotifier implements Notifier {

    private static final Logger LOGGER = LoggerFactory.getLogger(MacNotifier.class);
    private static final String DISPLAY = "display notification (item 2 of argv) with title (item 1 of argv)";

    private final CommandRunner runner;
    private final boolean sound;

    public MacNotifier(CommandRunner runner, boolean sound) {
        this.runner = runner;
        this.sound = sound;
    }

    @Override
    public void send(Notification notification) {
        CommandResult result = runner.run(command(notification));
        if (result != CommandResult.SUCCEEDED) {
            LOGGER.debug("osascript did not deliver the notification: {}", result);
        }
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
            command.add(notification.outcome() == Outcome.SUCCESS ? "Glass" : "Basso");
        }
        return command;
    }
}
