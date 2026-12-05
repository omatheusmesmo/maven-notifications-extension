package dev.omatheusmesmo.maven.notifications;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MessageFormatterTest {

    private final MessageFormatter formatter = new MessageFormatter();

    @Test
    void successDescribesTheBuildAndPrintsNothing() {
        BuildSummary summary = summary(Outcome.SUCCESS, false, 3, 0, List.of(),
                Optional.of(new ModuleTiming("api", Duration.ofMillis(4200))));

        Notification notification = formatter.notification(summary);

        assertEquals("Maven build succeeded", notification.title());
        assertEquals("Duration: 12.5s, 3 modules\nSlowest: api (4.2s)", notification.body());
        assertTrue(formatter.terminalLine(summary).isEmpty());
    }

    @Test
    void failureNamesTheFailedModulesInOneTerminalLine() {
        BuildSummary summary = summary(Outcome.FAILURE, false, 2, 2,
                List.of(
                        new ModuleFailure("core", Optional.of("surefire:test"), true),
                        new ModuleFailure("api", Optional.empty(), false)),
                Optional.empty());

        assertEquals(
                "Duration: 12.5s, 2 modules\nFailed: core (tests, surefire:test), api",
                formatter.notification(summary).body());
        assertEquals(
                "[notifications] Maven build failed after 12.5s: core (tests, surefire:test), api",
                formatter.terminalLine(summary).orElseThrow());
    }

    @Test
    void longFailureListsAreShortened() {
        List<ModuleFailure> failures = IntStream.range(0, 20)
                .mapToObj(index -> new ModuleFailure("m" + index, Optional.empty(), false))
                .toList();

        String line = formatter.terminalLine(summary(Outcome.FAILURE, false, 40, 25, failures, Optional.empty()))
                .orElseThrow();

        assertTrue(line.endsWith(": m0, m1, m2 and 22 more"), line);
    }

    @Test
    void slowSuccessPrintsOneLine() {
        BuildSummary summary = summary(Outcome.SUCCESS, true, 1, 0, List.of(), Optional.empty());

        assertEquals(
                "[notifications] Maven build succeeded but was slow after 12.5s",
                formatter.terminalLine(summary).orElseThrow());
    }

    @Test
    void emptyMetadataStillProducesAMessage() {
        BuildSummary summary = summary(Outcome.FAILURE, false, 0, 0, List.of(), Optional.empty());

        assertEquals("Duration: 12.5s", formatter.notification(summary).body());
        assertEquals("[notifications] Maven build failed after 12.5s", formatter.terminalLine(summary).orElseThrow());
    }

    @ParameterizedTest
    @CsvSource({"PT0.04S, 0.0s", "PT59.94S, 59.9s", "PT1M, 1m 0s", "PT12M5S, 12m 5s", "PT26H3M4S, 26h 3m 4s"})
    void formatsDurations(Duration duration, String expected) {
        assertEquals(expected, MessageFormatter.duration(duration));
    }

    private static BuildSummary summary(
            Outcome outcome,
            boolean slow,
            int modules,
            int failed,
            List<ModuleFailure> failures,
            Optional<ModuleTiming> slowest) {
        return new BuildSummary(
                outcome, Duration.ofMillis(12500), slow, modules, failed, failures, slowest, 0, List.of());
    }
}
