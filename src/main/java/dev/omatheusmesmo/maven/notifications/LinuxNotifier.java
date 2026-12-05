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
 * Sounds and icons come from the system first. Sound preference: the notification daemon when it can play sounds, then
 * the system sound theme, then the bundled sounds. Icons come from the installed themes, then the bundled ones.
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
    private final IconThemes icons;
    private final BundledAssets bundled;

    public LinuxNotifier(CommandRunner runner, boolean sound, List<Path> dataDirectories, BundledAssets bundled) {
        this.runner = runner;
        this.sound = sound;
        this.dataDirectories = List.copyOf(dataDirectories);
        this.icons = new IconThemes(this.dataDirectories);
        this.bundled = bundled;
    }

    @Override
    public void send(Notification notification) {
        NotificationKind kind = notification.kind();
        String event = soundEvent(kind);
        boolean daemonPlays = sound && daemonPlaysSounds();
        if (sound && !daemonPlays) {
            play(kind, event);
        }
        String hint = daemonPlays ? "string:sound-name:" + event : "boolean:suppress-sound:true";
        CommandResult result = runner.run(popup(notification, hint));
        if (result != CommandResult.SUCCEEDED) {
            LOGGER.debug("notify-send did not deliver the notification: {}", result);
            if (daemonPlays) {
                play(kind, event);
            }
        }
    }

    private boolean daemonPlaysSounds() {
        return runner.query(CAPABILITIES)
                .filter(capabilities -> capabilities.contains("'sound'"))
                .isPresent();
    }

    private static String soundEvent(NotificationKind kind) {
        return switch (kind) {
            case SUCCESS -> "complete";
            case FAILURE -> "dialog-error";
            case SLOW -> "dialog-warning";
        };
    }

    private void play(NotificationKind kind, String event) {
        boolean played = themeSound(event)
                .map(file -> launch("canberra-gtk-play", "-i", event) || playFile(file))
                .orElseGet(() -> bundled.sound(kind)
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

    private String icon(NotificationKind kind) {
        List<String> names = switch (kind) {
            case SUCCESS -> List.of("emblem-default", "emblem-success", "emblem-ok");
            case FAILURE -> List.of("dialog-error");
            case SLOW -> List.of("dialog-warning");
        };
        return names.stream()
                .filter(icons::provides)
                .findFirst()
                .or(() -> bundled.icon(kind).map(Path::toString))
                .orElse(names.get(0));
    }

    private List<String> popup(Notification notification, String hint) {
        boolean failure = notification.kind() == NotificationKind.FAILURE;
        return List.of(
                "notify-send",
                "--app-name=Maven",
                "--urgency=" + (failure ? "critical" : "normal"),
                "--icon=" + icon(notification.kind()),
                "--hint=" + hint,
                "--",
                notification.title(),
                escapeMarkup(notification.body()));
    }

    private static String escapeMarkup(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
