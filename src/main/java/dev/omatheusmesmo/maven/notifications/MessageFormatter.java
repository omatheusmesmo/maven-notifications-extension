package dev.omatheusmesmo.maven.notifications;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

public final class MessageFormatter {

    static final String PREFIX = "[notifications] ";
    private static final int LISTED_FAILURES = 3;

    public Notification notification(BuildSummary summary) {
        List<String> lines = new ArrayList<>();
        lines.add(overview(summary));
        failures(summary).ifPresent(failed -> lines.add("Failed: " + failed));
        summary.slowestModule()
                .ifPresent(slowest ->
                        lines.add("Slowest: " + slowest.module() + " (" + duration(slowest.duration()) + ")"));
        return new Notification(summary.outcome(), title(summary), String.join("\n", lines));
    }

    /** At most one line, and only for a failed or slow build. */
    public Optional<String> terminalLine(BuildSummary summary) {
        if (summary.outcome() == Outcome.SUCCESS && !summary.slow()) {
            return Optional.empty();
        }
        String line = PREFIX + title(summary) + " after " + duration(summary.duration())
                + failures(summary).map(failed -> ": " + failed).orElse("");
        return Optional.of(line.replaceAll("\\R", " "));
    }

    private static String title(BuildSummary summary) {
        if (summary.outcome() == Outcome.FAILURE) {
            return "Maven build failed";
        }
        return summary.slow() ? "Maven build succeeded but was slow" : "Maven build succeeded";
    }

    private static String overview(BuildSummary summary) {
        String time = "Duration: " + duration(summary.duration());
        return switch (summary.moduleCount()) {
            case 0 -> time;
            case 1 -> time + ", 1 module";
            default -> time + ", " + summary.moduleCount() + " modules";
        };
    }

    private static Optional<String> failures(BuildSummary summary) {
        if (summary.failures().isEmpty()) {
            return Optional.empty();
        }
        String listed = summary.failures().stream()
                .limit(LISTED_FAILURES)
                .map(MessageFormatter::describe)
                .collect(Collectors.joining(", "));
        int hidden = summary.failedModuleCount() - Math.min(LISTED_FAILURES, summary.failures().size());
        return Optional.of(hidden > 0 ? listed + " and " + hidden + " more" : listed);
    }

    private static String describe(ModuleFailure failure) {
        return failure.goal()
                .map(goal -> failure.module() + " (" + (failure.testFailure() ? "tests, " : "") + goal + ")")
                .orElse(failure.module());
    }

    static String duration(Duration duration) {
        if (duration.compareTo(Duration.ofMinutes(1)) < 0) {
            return String.format(Locale.ROOT, "%.1fs", duration.toMillis() / 1000.0);
        }
        String seconds = duration.toSecondsPart() + "s";
        String minutes = duration.toMinutesPart() + "m ";
        return duration.toHours() > 0 ? duration.toHours() + "h " + minutes + seconds : minutes + seconds;
    }
}
