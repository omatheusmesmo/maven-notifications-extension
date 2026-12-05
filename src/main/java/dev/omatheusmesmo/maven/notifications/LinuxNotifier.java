package dev.omatheusmesmo.maven.notifications;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Sound preference: the notification daemon when it can play sounds, then the system sound theme, then the sounds
 * bundled with the extension.
 */
public final class LinuxNotifier implements Notifier {

    private static final Logger LOGGER = LoggerFactory.getLogger(LinuxNotifier.class);
    private static final List<String> CAPABILITIES = List.of(
            "gdbus", "call", "--session",
            "--dest", "org.freedesktop.Notifications",
            "--object-path", "/org/freedesktop/Notifications",
            "--method", "org.freedesktop.Notifications.GetCapabilities");

    private final CommandRunner runner;
    private final boolean sound;
    private final List<Path> dataDirectories;
    private final BundledSounds bundled;

    public LinuxNotifier(CommandRunner runner, boolean sound, List<Path> dataDirectories, BundledSounds bundled) {
        this.runner = runner;
        this.sound = sound;
        this.dataDirectories = List.copyOf(dataDirectories);
        this.bundled = bundled;
    }

    @Override
    public void send(Notification notification) {
        String event = notification.outcome() == Outcome.SUCCESS ? "complete" : "dialog-error";
        boolean daemonPlays = sound && daemonPlaysSounds();
        if (sound && !daemonPlays) {
            play(notification.outcome(), event);
        }
        String hint = daemonPlays ? "string:sound-name:" + event : "boolean:suppress-sound:true";
        CommandResult result = runner.run(popup(notification, hint));
        if (result != CommandResult.SUCCEEDED) {
            LOGGER.debug("notify-send did not deliver the notification: {}", result);
            if (daemonPlays) {
                play(notification.outcome(), event);
            }
        }
    }

    private boolean daemonPlaysSounds() {
        return runner.query(CAPABILITIES)
                .filter(capabilities -> capabilities.contains("'sound'"))
                .isPresent();
    }

    private void play(Outcome outcome, String event) {
        boolean played = themeSound(event)
                .map(file -> launch("canberra-gtk-play", "-i", event) || playFile(file))
                .orElseGet(() -> bundled.file(outcome)
                        .map(file -> playFile(file) || launch("aplay", "-q", file.toString()))
                        .orElse(false));
        if (!played) {
            LOGGER.debug("No sound player available");
        }
    }

    private Optional<Path> themeSound(String event) {
        return dataDirectories.stream()
                .flatMap(directory -> Stream.of(".oga", ".ogg", ".wav")
                        .map(extension -> directory.resolve("sounds/freedesktop/stereo/" + event + extension)))
                .filter(Files::isRegularFile)
                .findFirst();
    }

    private boolean playFile(Path file) {
        return launch("pw-play", file.toString()) || launch("paplay", file.toString());
    }

    private boolean launch(String... command) {
        return runner.launch(List.of(command), Map.of());
    }

    private static List<String> popup(Notification notification, String hint) {
        boolean success = notification.outcome() == Outcome.SUCCESS;
        return List.of(
                "notify-send",
                "--app-name=Maven",
                "--urgency=" + (success ? "normal" : "critical"),
                "--icon=" + (success ? "dialog-information" : "dialog-error"),
                "--hint=" + hint,
                "--",
                notification.title(),
                escapeMarkup(notification.body()));
    }

    private static String escapeMarkup(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
