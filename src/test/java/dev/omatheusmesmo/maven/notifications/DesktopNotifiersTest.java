package dev.omatheusmesmo.maven.notifications;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class DesktopNotifiersTest {

    private static final Notification SUCCESS = new Notification(Outcome.SUCCESS, "Build succeeded", "3 modules");
    private static final Notification FAILURE = new Notification(Outcome.FAILURE, "Build failed", "<core> & api");

    @ParameterizedTest
    @CsvSource({"Linux, LinuxNotifier", "Mac OS X, MacNotifier", "Windows 11, WindowsNotifier"})
    void selectsTheNotifierForTheOperatingSystem(String system, String expected) {
        Notifier notifier = DesktopNotifiers
                .forOperatingSystem(system, new RecordingRunner(CommandResult.SUCCEEDED), true)
                .orElseThrow();

        assertEquals(expected, notifier.getClass().getSimpleName());
    }

    @Test
    void unsupportedSystemHasNoNotifier() {
        assertTrue(DesktopNotifiers
                .forOperatingSystem("FreeBSD", new RecordingRunner(CommandResult.SUCCEEDED), true)
                .isEmpty());
    }

    @Test
    void linuxPlaysADifferentSoundForSuccessAndFailure() {
        RecordingRunner runner = new RecordingRunner(CommandResult.SUCCEEDED);
        LinuxNotifier notifier = new LinuxNotifier(runner, true);

        notifier.send(SUCCESS);
        notifier.send(FAILURE);

        assertEquals(
                List.of(
                        List.of("canberra-gtk-play", "-i", "complete"),
                        List.of("canberra-gtk-play", "-i", "dialog-error")),
                runner.launched);
    }

    @Test
    void linuxFallsBackToTheNextSoundPlayer() {
        RecordingRunner runner = new RecordingRunner(CommandResult.SUCCEEDED, "canberra-gtk-play", "pw-play");

        new LinuxNotifier(runner, true).send(SUCCESS);

        assertEquals("paplay", runner.launched.getFirst().getFirst());
        assertEquals(1, runner.launched.size());
    }

    @Test
    void linuxStillShowsThePopupWithoutAnySoundPlayer() {
        RecordingRunner runner =
                new RecordingRunner(CommandResult.SUCCEEDED, "canberra-gtk-play", "pw-play", "paplay");

        new LinuxNotifier(runner, true).send(SUCCESS);

        assertTrue(runner.launched.isEmpty());
        assertEquals("notify-send", runner.ran.getFirst().getFirst());
    }

    @Test
    void linuxEscapesMarkupAndMarksFailuresCritical() {
        RecordingRunner runner = new RecordingRunner(CommandResult.SUCCEEDED);

        new LinuxNotifier(runner, false).send(FAILURE);

        List<String> command = runner.ran.getFirst();
        assertTrue(command.contains("--urgency=critical"));
        assertEquals("&lt;core&gt; &amp; api", command.getLast());
        assertTrue(runner.launched.isEmpty());
    }

    @ParameterizedTest
    @EnumSource(CommandResult.class)
    void deliveryResultNeverEscapesTheNotifier(CommandResult result) {
        assertDoesNotThrow(() -> new LinuxNotifier(new RecordingRunner(result), true).send(FAILURE));
        assertDoesNotThrow(() -> new MacNotifier(new RecordingRunner(result), true).send(FAILURE));
    }

    @Test
    void macPassesTextAsArgumentsAndAddsSoundOnlyWhenEnabled() {
        RecordingRunner loud = new RecordingRunner(CommandResult.SUCCEEDED);
        RecordingRunner quiet = new RecordingRunner(CommandResult.SUCCEEDED);

        new MacNotifier(loud, true).send(FAILURE);
        new MacNotifier(quiet, false).send(FAILURE);

        assertEquals("Basso", loud.ran.getFirst().getLast());
        assertEquals(FAILURE.body(), quiet.ran.getFirst().getLast());
        assertFalse(String.join(" ", quiet.ran.getFirst()).contains("sound name"));
    }

    @Test
    void windowsKeepsTextOutOfTheScript() {
        RecordingRunner runner = new RecordingRunner(CommandResult.SUCCEEDED);

        new WindowsNotifier(runner, true).send(FAILURE);

        String script = runner.launched.getFirst().getLast();
        assertFalse(script.contains(FAILURE.body()));
        assertFalse(script.contains("\""));
        assertTrue(script.contains("Notification.Reminder"));
        assertEquals(FAILURE.body(), runner.environments.getFirst().get(WindowsNotifier.BODY_VARIABLE));
    }

    @Test
    void windowsToastIsSilentWhenSoundIsDisabled() {
        RecordingRunner runner = new RecordingRunner(CommandResult.SUCCEEDED);

        new WindowsNotifier(runner, false).send(SUCCESS);

        assertTrue(runner.launched.getFirst().getLast().contains("silent=''true''"));
    }

    @Test
    void windowsWithoutPowerShellIsANoOp() {
        RecordingRunner runner = new RecordingRunner(CommandResult.SUCCEEDED, "powershell.exe");

        assertDoesNotThrow(() -> new WindowsNotifier(runner, true).send(SUCCESS));
        assertTrue(runner.launched.isEmpty());
    }
}
