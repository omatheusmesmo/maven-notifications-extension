package dev.omatheusmesmo.maven.notifications;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

final class RecordingRunner implements CommandRunner {

    final List<List<String>> ran = new ArrayList<>();
    final List<List<String>> launched = new ArrayList<>();
    final List<Map<String, String>> environments = new ArrayList<>();

    String capabilities = "(['body'],)";

    private final CommandResult result;
    private final Set<String> missing;

    RecordingRunner(CommandResult result, String... missing) {
        this.result = result;
        this.missing = Set.of(missing);
    }

    @Override
    public CommandResult run(List<String> command) {
        ran.add(command);
        return missing.contains(command.getFirst()) ? CommandResult.MISSING : result;
    }

    @Override
    public Optional<String> query(List<String> command) {
        return Optional.of(capabilities);
    }

    @Override
    public boolean launch(List<String> command, Map<String, String> environment) {
        if (missing.contains(command.getFirst())) {
            return false;
        }
        launched.add(command);
        environments.add(environment);
        return true;
    }
}
