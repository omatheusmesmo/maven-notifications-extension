package dev.omatheusmesmo.maven.notifications;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ProcessCommandRunner implements CommandRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(ProcessCommandRunner.class);

    private final Duration timeout;

    public ProcessCommandRunner(Duration timeout) {
        this.timeout = timeout;
    }

    @Override
    public CommandResult run(List<String> command) {
        Process process;
        try {
            process = start(command, Map.of());
        } catch (IOException e) {
            LOGGER.debug("Unable to start {}", command.getFirst(), e);
            return CommandResult.MISSING;
        }
        try {
            if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                process.destroyForcibly();
                return CommandResult.TIMED_OUT;
            }
        } catch (InterruptedException e) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            return CommandResult.FAILED;
        }
        return process.exitValue() == 0 ? CommandResult.SUCCEEDED : CommandResult.FAILED;
    }

    @Override
    public boolean launch(List<String> command, Map<String, String> environment) {
        try {
            start(command, environment);
            return true;
        } catch (IOException e) {
            LOGGER.debug("Unable to start {}", command.getFirst(), e);
            return false;
        }
    }

    private static Process start(List<String> command, Map<String, String> environment) throws IOException {
        ProcessBuilder builder = new ProcessBuilder(command)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD);
        builder.environment().putAll(environment);
        Process process = builder.start();
        process.getOutputStream().close();
        return process;
    }
}
