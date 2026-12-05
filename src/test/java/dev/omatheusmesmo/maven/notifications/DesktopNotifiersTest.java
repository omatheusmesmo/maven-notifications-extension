package dev.omatheusmesmo.maven.notifications;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class DesktopNotifiersTest {

    @TempDir
    Path directory;

    private static final Notification SUCCESS = new Notification(Outcome.SUCCESS, "Build succeeded", "3 modules");
    private static final Notification FAILURE = new Notification(Outcome.FAILURE, "Build failed", "<core> & api");

    @ParameterizedTest
    @CsvSource({"Linux, LinuxNotifier", "Mac OS X, MacNotifier", "Windows 11, WindowsNotifier"})
    void selectsTheNotifierForTheOperatingSystem(String system, String expected) {
        Notifier notifier = DesktopNotifiers
                .forOperatingSystem(system, new RecordingRunner(CommandResult.SUCCEEDED), true, Map.of(), "/home/user")
                .orElseThrow();

        assertEquals(expected, notifier.getClass().getSimpleName());
    }

    @Test
    void unsupportedSystemHasNoNotifier() {
        assertTrue(DesktopNotifiers
                .forOperatingSystem("FreeBSD", new RecordingRunner(CommandResult.SUCCEEDED), true, Map.of(), "/home/user")
                .isEmpty());
    }

    @Test
    void linuxPlaysADifferentSoundForSuccessAndFailure() throws IOException {
        installSystemSounds();
        RecordingRunner runner = new RecordingRunner(CommandResult.SUCCEEDED);
        LinuxNotifier notifier = linux(runner, true);

        notifier.send(SUCCESS);
        notifier.send(FAILURE);

        assertEquals(
                List.of(
                        List.of("canberra-gtk-play", "-i", "complete"),
                        List.of("canberra-gtk-play", "-i", "dialog-error")),
                runner.launched);
    }

    @Test
    void linuxFallsBackToTheNextSoundPlayer() throws IOException {
        installSystemSounds();
        RecordingRunner runner = new RecordingRunner(CommandResult.SUCCEEDED, "canberra-gtk-play", "pw-play");

        linux(runner, true).send(SUCCESS);

        assertEquals("paplay", runner.launched.getFirst().getFirst());
        assertEquals(1, runner.launched.size());
    }

    @Test
    void linuxStillShowsThePopupWithoutAnySoundPlayer() {
        RecordingRunner runner =
                new RecordingRunner(CommandResult.SUCCEEDED, "canberra-gtk-play", "pw-play", "paplay", "aplay");

        linux(runner, true).send(SUCCESS);

        assertTrue(runner.launched.isEmpty());
        assertEquals("notify-send", runner.ran.getFirst().getFirst());
    }

    @Test
    void linuxEscapesMarkupAndMarksFailuresCritical() {
        RecordingRunner runner = new RecordingRunner(CommandResult.SUCCEEDED);

        linux(runner, false).send(FAILURE);

        List<String> command = runner.ran.getFirst();
        assertTrue(command.contains("--urgency=critical"));
        assertEquals("&lt;core&gt; &amp; api", command.getLast());
        assertTrue(runner.launched.isEmpty());
    }

    @ParameterizedTest
    @EnumSource(CommandResult.class)
    void deliveryResultNeverEscapesTheNotifier(CommandResult result) {
        assertDoesNotThrow(() -> linux(new RecordingRunner(result), true).send(FAILURE));
        assertDoesNotThrow(() -> mac(new RecordingRunner(result), true).send(FAILURE));
    }

    @Test
    void macPassesTextAsArgumentsAndAddsSoundOnlyWhenEnabled() {
        RecordingRunner loud = new RecordingRunner(CommandResult.SUCCEEDED);
        RecordingRunner quiet = new RecordingRunner(CommandResult.SUCCEEDED);

        mac(loud, true).send(FAILURE);
        mac(quiet, false).send(FAILURE);

        assertEquals("Basso", loud.ran.getFirst().getLast());
        assertEquals(FAILURE.body(), quiet.ran.getFirst().getLast());
        assertFalse(String.join(" ", quiet.ran.getFirst()).contains("sound name"));
    }

    @Test
    void windowsKeepsTextOutOfTheScript() {
        RecordingRunner runner = new RecordingRunner(CommandResult.SUCCEEDED);

        windows(runner, true).send(FAILURE);

        String script = runner.launched.getFirst().getLast();
        assertFalse(script.contains(FAILURE.body()));
        assertFalse(script.contains("\""));
        assertTrue(script.contains("Notification.Reminder"));
        assertEquals(FAILURE.body(), runner.environments.getFirst().get(WindowsNotifier.BODY_VARIABLE));
    }

    @Test
    void windowsToastIsSilentWhenSoundIsDisabled() {
        RecordingRunner runner = new RecordingRunner(CommandResult.SUCCEEDED);

        windows(runner, false).send(SUCCESS);

        assertTrue(runner.launched.getFirst().getLast().contains("silent=''true''"));
    }

    @Test
    void windowsWithoutPowerShellIsANoOp() {
        RecordingRunner runner = new RecordingRunner(CommandResult.SUCCEEDED, "powershell.exe");

        assertDoesNotThrow(() -> windows(runner, true).send(SUCCESS));
        assertTrue(runner.launched.isEmpty());
    }

    @Test
    void linuxLetsACapableDaemonPlayTheSound() throws IOException {
        installSystemSounds();
        RecordingRunner runner = new RecordingRunner(CommandResult.SUCCEEDED);
        runner.capabilities = "(['body', 'sound'],)";

        linux(runner, true).send(FAILURE);

        assertTrue(runner.launched.isEmpty());
        assertTrue(runner.ran.getFirst().contains("--hint=string:sound-name:dialog-error"));
    }

    @Test
    void linuxPlaysItselfWhenTheCapableDaemonCannotShowTheNotification() throws IOException {
        installSystemSounds();
        RecordingRunner runner = new RecordingRunner(CommandResult.FAILED);
        runner.capabilities = "(['sound'],)";

        linux(runner, true).send(SUCCESS);

        assertEquals("canberra-gtk-play", runner.launched.getFirst().getFirst());
    }

    @Test
    void linuxUsesTheBundledSoundOnlyWithoutSystemSounds() throws IOException {
        RecordingRunner runner = new RecordingRunner(CommandResult.SUCCEEDED);

        linux(runner, true).send(SUCCESS);

        Path extracted = directory.resolve("cache/success.wav");
        assertEquals(List.of(List.of("pw-play", extracted.toString())), runner.launched);
        assertTrue(Files.size(extracted) > 1000);
    }

    @Test
    void linuxAsksTheDaemonToStayQuietWhenSoundIsDisabled() {
        RecordingRunner runner = new RecordingRunner(CommandResult.SUCCEEDED);
        runner.capabilities = "(['sound'],)";

        linux(runner, false).send(SUCCESS);

        assertTrue(runner.launched.isEmpty());
        assertTrue(runner.ran.getFirst().contains("--hint=boolean:suppress-sound:true"));
    }

    @Test
    void macPlaysTheSystemSoundWhenTheNotificationCannotBeShown() throws IOException {
        Path glass = Files.createFile(Files.createDirectories(directory.resolve("mac")).resolve("Glass.aiff"));
        RecordingRunner runner = new RecordingRunner(CommandResult.FAILED);

        mac(runner, true).send(SUCCESS);
        mac(runner, true).send(FAILURE);

        assertEquals(
                List.of(
                        List.of("afplay", glass.toString()),
                        List.of("afplay", directory.resolve("cache/failure.wav").toString())),
                runner.launched);
    }

    @Test
    void windowsOffersTheBundledSoundAsTheLastResort() {
        RecordingRunner runner = new RecordingRunner(CommandResult.SUCCEEDED);

        windows(runner, true).send(SUCCESS);

        String script = runner.launched.getFirst().getLast();
        assertTrue(script.indexOf("ms-winsoundevent") < script.indexOf("catch"));
        assertTrue(script.contains("Media\\Windows Notify System Generic.wav"));
        assertEquals(
                directory.resolve("cache/success.wav").toString(),
                runner.environments.getFirst().get(WindowsNotifier.SOUND_VARIABLE));
    }

    private void installSystemSounds() throws IOException {
        Path sounds = Files.createDirectories(directory.resolve("share/sounds/freedesktop/stereo"));
        Files.createFile(sounds.resolve("complete.oga"));
        Files.createFile(sounds.resolve("dialog-error.oga"));
    }

    private LinuxNotifier linux(CommandRunner runner, boolean sound) {
        return new LinuxNotifier(runner, sound, List.of(directory.resolve("share")), bundled());
    }

    private MacNotifier mac(CommandRunner runner, boolean sound) {
        return new MacNotifier(runner, sound, directory.resolve("mac"), bundled());
    }

    private WindowsNotifier windows(CommandRunner runner, boolean sound) {
        return new WindowsNotifier(runner, sound, bundled());
    }

    private BundledSounds bundled() {
        return new BundledSounds(directory.resolve("cache"));
    }
}
