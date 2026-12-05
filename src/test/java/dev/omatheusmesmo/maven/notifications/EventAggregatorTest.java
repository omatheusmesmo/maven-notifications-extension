package dev.omatheusmesmo.maven.notifications;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

class EventAggregatorTest {

    private final AtomicLong now = new AtomicLong();

    @Test
    void summarizesASuccessfulBuildWithItsSlowestModule() {
        EventAggregator aggregator = aggregator(Optional.empty());
        aggregator.reactorSize(2);
        build(aggregator, "core", 3);
        build(aggregator, "api", 8);

        BuildSummary summary = aggregator.summarize(false);

        assertEquals(Outcome.SUCCESS, summary.outcome());
        assertEquals(Duration.ofSeconds(11), summary.duration());
        assertEquals(2, summary.moduleCount());
        assertEquals(Optional.of(new ModuleTiming("api", Duration.ofSeconds(8))), summary.slowestModule());
        assertFalse(summary.slow());
    }

    @Test
    void attributesAModuleFailureToTheFailingTestGoal() {
        EventAggregator aggregator = aggregator(Optional.empty());
        aggregator.moduleStarted("g:core");
        aggregator.mojoFinished("g:core", "core", "surefire:test", true, true);
        aggregator.moduleFailed("g:core", "core");

        BuildSummary summary = aggregator.summarize(true);

        assertEquals(Outcome.FAILURE, summary.outcome());
        assertEquals(List.of(new ModuleFailure("core", Optional.of("surefire:test"), true)), summary.failures());
    }

    @Test
    void sessionFailureWithoutAnyModuleIsStillAFailure() {
        BuildSummary summary = aggregator(Optional.empty()).summarize(true);

        assertEquals(Outcome.FAILURE, summary.outcome());
        assertEquals(0, summary.moduleCount());
        assertTrue(summary.slowestModule().isEmpty());
    }

    @Test
    void flagsOnlyBuildsLongerThanTheThreshold() {
        EventAggregator exact = aggregator(Optional.of(Duration.ofSeconds(5)));
        build(exact, "core", 5);
        boolean atThreshold = exact.summarize(false).slow();

        EventAggregator over = aggregator(Optional.of(Duration.ofSeconds(5)));
        build(over, "core", 6);

        assertFalse(atThreshold);
        assertTrue(over.summarize(false).slow());
    }

    @Test
    void memoryStaysBoundedInALargeReactor() {
        EventAggregator aggregator = aggregator(Optional.empty());
        IntStream.range(0, 500).forEach(index -> {
            String name = "module-" + index;
            aggregator.moduleStarted(name);
            aggregator.mojoFinished(name, name, "compiler:compile", false, true);
            aggregator.moduleFailed(name, name);
        });

        BuildSummary summary = aggregator.summarize(true);

        assertEquals(500, summary.failedModuleCount());
        assertEquals(500, summary.mojoCount());
        assertEquals(EventAggregator.MAX_FAILURES, summary.failures().size());
        assertEquals(EventAggregator.MAX_RECENT_MOJOS, summary.recentMojos().size());
        assertEquals("module-499", Lists.last(summary.recentMojos()).module());
    }

    @Test
    void countsEveryEventFromParallelModules() throws InterruptedException {
        EventAggregator aggregator = aggregator(Optional.empty());
        ExecutorService threads = Executors.newFixedThreadPool(8);
        IntStream.range(0, 400).forEach(index -> threads.execute(() -> {
            String name = "module-" + index;
            aggregator.moduleStarted(name);
            aggregator.mojoFinished(name, name, "compiler:compile", false, false);
            aggregator.moduleSucceeded(name, name);
        }));
        threads.shutdown();
        assertTrue(threads.awaitTermination(30, TimeUnit.SECONDS));

        BuildSummary summary = aggregator.summarize(false);

        assertEquals(400, summary.moduleCount());
        assertEquals(400, summary.mojoCount());
    }

    private EventAggregator aggregator(Optional<Duration> threshold) {
        return new EventAggregator(now::get, threshold, "shop");
    }

    private void build(EventAggregator aggregator, String name, int seconds) {
        aggregator.moduleStarted(name);
        now.addAndGet(Duration.ofSeconds(seconds).toNanos());
        aggregator.moduleSucceeded(name, name);
    }
}
