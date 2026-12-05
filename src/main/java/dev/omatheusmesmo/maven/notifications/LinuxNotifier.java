package dev.omatheusmesmo.maven.notifications;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LinuxNotifier implements Notifier {

    private static final Logger LOGGER = LoggerFactory.getLogger(LinuxNotifier.class);
    private static final String SOUND_DIRECTORY = "/usr/share/sounds/freedesktop/stereo/";

    private final CommandRunner runner;
    private final boolean sound;

    public LinuxNotifier(CommandRunner runner, boolean sound) {
        this.runner = runner;
        this.sound = sound;
    }

    @Override
    public void send(Notification notification) {
        if (sound) {
            play(notification.outcome());
        }
        CommandResult result = runner.run(popup(notification));
        if (result != CommandResult.SUCCEEDED) {
            LOGGER.debug("notify-send did not deliver the notification: {}", result);
        }
    }

    private void play(Outcome outcome) {
        String event = outcome == Outcome.SUCCESS ? "complete" : "dialog-error";
        String file = SOUND_DIRECTORY + event + ".oga";
        boolean played = runner.launch(List.of("canberra-gtk-play", "-i", event), Map.of())
                || runner.launch(List.of("pw-play", file), Map.of())
                || runner.launch(List.of("paplay", file), Map.of());
        if (!played) {
            LOGGER.debug("No sound player available");
        }
    }

    private static List<String> popup(Notification notification) {
        boolean success = notification.outcome() == Outcome.SUCCESS;
        return List.of(
                "notify-send",
                "--app-name=Maven",
                "--urgency=" + (success ? "normal" : "critical"),
                "--icon=" + (success ? "dialog-information" : "dialog-error"),
                "--",
                notification.title(),
                escapeMarkup(notification.body()));
    }

    private static String escapeMarkup(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
