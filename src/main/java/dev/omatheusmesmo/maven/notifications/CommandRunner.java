package dev.omatheusmesmo.maven.notifications;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface CommandRunner {

    /** Runs the command and waits for it, killing it when it exceeds the runner timeout. */
    CommandResult run(List<String> command);

    /** Runs a command with a short output, returning it only when the command succeeds in time. */
    Optional<String> query(List<String> command);

    /** Starts the command without waiting, so it may outlive the build. Returns false when it cannot be started. */
    boolean launch(List<String> command, Map<String, String> environment);
}
