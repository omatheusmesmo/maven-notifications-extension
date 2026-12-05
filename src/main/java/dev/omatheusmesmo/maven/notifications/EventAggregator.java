package dev.omatheusmesmo.maven.notifications;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.LongSupplier;

/** In-memory view of a build. Memory stays bounded and every method is safe for parallel reactor builds. */
public final class EventAggregator {

    static final int MAX_FAILURES = 20;
    static final int MAX_RECENT_MOJOS = 50;

    private final LongSupplier nanoTime;
    private final Optional<Duration> slowThreshold;
    private final long startedAt;

    private final Map<String, Long> runningModules = new HashMap<>();
    private final Map<String, FailedGoal> failedGoals = new HashMap<>();
    private final List<ModuleFailure> failures = new ArrayList<>();
    private final Deque<MojoRecord> recentMojos = new ArrayDeque<>();

    private String project;
    private ModuleTiming slowestModule;
    private int reactorSize;
    private int finishedModules;
    private int failedModules;
    private long mojoCount;

    public EventAggregator(LongSupplier nanoTime, Optional<Duration> slowThreshold, String project) {
        this.project = project;
        this.nanoTime = nanoTime;
        this.slowThreshold = slowThreshold;
        this.startedAt = nanoTime.getAsLong();
    }

    /** Replaces the name given at construction, once Maven has read the top level project. */
    public synchronized void project(String name) {
        project = name;
    }

    public synchronized void reactorSize(int size) {
        reactorSize = size;
    }

    public synchronized void moduleStarted(String key) {
        runningModules.put(key, nanoTime.getAsLong());
    }

    public synchronized void moduleSucceeded(String key, String name) {
        finishModule(key, name);
        failedGoals.remove(key);
    }

    public synchronized void moduleFailed(String key, String name) {
        finishModule(key, name);
        FailedGoal failed = failedGoals.remove(key);
        failedModules++;
        if (failures.size() < MAX_FAILURES) {
            failures.add(new ModuleFailure(
                    name, Optional.ofNullable(failed).map(FailedGoal::goal), failed != null && failed.test()));
        }
    }

    public synchronized void mojoFinished(String key, String name, String goal, boolean test, boolean failed) {
        mojoCount++;
        if (recentMojos.size() == MAX_RECENT_MOJOS) {
            recentMojos.removeFirst();
        }
        recentMojos.addLast(new MojoRecord(name, goal, failed));
        if (failed) {
            failedGoals.put(key, new FailedGoal(goal, test));
        }
    }

    public synchronized BuildSummary summarize(boolean sessionFailed) {
        Duration duration = elapsedSince(startedAt);
        return new BuildSummary(
                project,
                sessionFailed || failedModules > 0 ? Outcome.FAILURE : Outcome.SUCCESS,
                duration,
                slowThreshold.filter(threshold -> duration.compareTo(threshold) > 0),
                Math.max(reactorSize, finishedModules),
                failedModules,
                failures,
                Optional.ofNullable(slowestModule),
                mojoCount,
                List.copyOf(recentMojos));
    }

    private void finishModule(String key, String name) {
        finishedModules++;
        Long started = runningModules.remove(key);
        if (started == null) {
            return;
        }
        Duration duration = elapsedSince(started);
        if (slowestModule == null || duration.compareTo(slowestModule.duration()) > 0) {
            slowestModule = new ModuleTiming(name, duration);
        }
    }

    private Duration elapsedSince(long start) {
        return Duration.ofNanos(nanoTime.getAsLong() - start);
    }

    private record FailedGoal(String goal, boolean test) {
    }
}
