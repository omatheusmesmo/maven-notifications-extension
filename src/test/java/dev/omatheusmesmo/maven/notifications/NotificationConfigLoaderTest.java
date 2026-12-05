package dev.omatheusmesmo.maven.notifications;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NotificationConfigLoaderTest {

    @TempDir
    Path directory;

    @Test
    void missingFileProducesDefaults() {
        NotificationConfig config =
                NotificationConfigLoader.load(directory.resolve("absent.properties"), Map.of(), new Properties());

        assertEquals(NotificationConfig.defaults(), config);
    }

    @Test
    void fileOverridesDefaults() throws IOException {
        NotificationConfig config = load("notifications.mode=off", Map.of(), new Properties());

        assertEquals(NotificationMode.OFF, config.mode());
    }

    @Test
    void environmentOverridesFile() throws IOException {
        NotificationConfig config =
                load("notifications.mode=off", Map.of("MVN_NOTIFICATIONS_MODE", "on"), new Properties());

        assertEquals(NotificationMode.ON, config.mode());
    }

    @Test
    void commandLineOverridesEnvironmentAndFile() throws IOException {
        NotificationConfig config = load(
                "notifications.mode=off",
                Map.of("MVN_NOTIFICATIONS_MODE", "on"),
                properties("notifications.mode", "AUTO"));

        assertEquals(NotificationMode.AUTO, config.mode());
    }

    @Test
    void invalidModeFallsThroughToTheNextSource() throws IOException {
        NotificationConfig config = load(
                "notifications.mode=off",
                Map.of("MVN_NOTIFICATIONS_MODE", "loud"),
                properties("notifications.mode", " "));

        assertEquals(NotificationMode.OFF, config.mode());
    }

    @Test
    void invalidModeEverywhereResolvesToAuto() throws IOException {
        NotificationConfig config = load("notifications.mode=sometimes", Map.of(), new Properties());

        assertEquals(NotificationMode.AUTO, config.mode());
    }

    @Test
    void soundIsOnByDefaultAndFollowsPrecedence() throws IOException {
        assertTrue(load("", Map.of(), new Properties()).sound());
        assertFalse(load("notifications.sound=off", Map.of(), new Properties()).sound());
        assertTrue(load("notifications.sound=off", Map.of("MVN_NOTIFICATIONS_SOUND", "on"), new Properties())
                .sound());
        assertFalse(load(
                        "notifications.sound=on",
                        Map.of("MVN_NOTIFICATIONS_SOUND", "on"),
                        properties("notifications.sound", "off"))
                .sound());
    }

    @Test
    void thresholdIsReadAsIso8601() throws IOException {
        NotificationConfig config = load("notifications.slow-build-threshold=PT5M", Map.of(), new Properties());

        assertEquals(Optional.of(Duration.ofMinutes(5)), config.slowBuildThreshold());
    }

    @ParameterizedTest
    @ValueSource(strings = {"5m", "soon", "PT0S", "PT-3S"})
    void unusableThresholdIsIgnored(String value) throws IOException {
        NotificationConfig config = load("notifications.slow-build-threshold=" + value, Map.of(), new Properties());

        assertTrue(config.slowBuildThreshold().isEmpty());
    }

    @Test
    void agentPoliciesComeFromTheFileAndSkipInvalidOnes() throws IOException {
        NotificationConfig config = load(
                """
                notifications.agents.claude-code=desktop-off
                notifications.agents.opencode=on
                notifications.agents.codex=off
                notifications.agents.cursor=maybe
                """,
                Map.of(),
                new Properties());

        assertEquals(
                Map.of(
                        "claude-code", AgentPolicy.DESKTOP_OFF,
                        "opencode", AgentPolicy.ON,
                        "codex", AgentPolicy.OFF),
                config.agentPolicies());
        assertEquals(AgentPolicy.DESKTOP_OFF, config.policyFor("cursor"));
    }

    @Test
    void malformedFileNeverFailsAndProducesDefaults() throws IOException {
        NotificationConfig config = load("notifications.mode=off\nbroken=\\uZZZZ", Map.of(), new Properties());

        assertEquals(NotificationConfig.defaults(), config);
    }

    @Test
    void fileWithInvalidEncodingProducesDefaults() throws IOException {
        Path file = Files.write(directory.resolve("binary.properties"), new byte[] {(byte) 0xC3, (byte) 0x28});

        assertEquals(NotificationConfig.defaults(), NotificationConfigLoader.load(file, Map.of(), new Properties()));
    }

    private NotificationConfig load(String content, Map<String, String> environment, Properties userProperties)
            throws IOException {
        Path file = Files.writeString(directory.resolve("notifications.properties"), content, StandardCharsets.UTF_8);
        return NotificationConfigLoader.load(file, environment, userProperties);
    }

    private static Properties properties(String key, String value) {
        Properties properties = new Properties();
        properties.setProperty(key, value);
        return properties;
    }
}
