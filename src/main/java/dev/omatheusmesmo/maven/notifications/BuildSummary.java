package dev.omatheusmesmo.maven.notifications;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

public record BuildSummary(
        Outcome outcome,
        Duration duration,
        boolean slow,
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
}
