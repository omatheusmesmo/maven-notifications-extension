package dev.omatheusmesmo.maven.notifications;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

public record BuildSummary(
        String project,
        Outcome outcome,
        Duration duration,
        Optional<Duration> exceededThreshold,
        int moduleCount,
        int failedModuleCount,
        List<ModuleFailure> failures,
        Optional<ModuleTiming> slowestModule,
        long mojoCount,
        List<MojoRecord> recentMojos) {

    public BuildSummary {
        failures = List.copyOf(failures);
        recentMojos = List.copyOf(recentMojos);
    }

    public boolean slow() {
        return exceededThreshold.isPresent();
    }

    public NotificationKind kind() {
        if (outcome == Outcome.FAILURE) {
            return NotificationKind.FAILURE;
        }
        return slow() ? NotificationKind.SLOW : NotificationKind.SUCCESS;
    }
}
