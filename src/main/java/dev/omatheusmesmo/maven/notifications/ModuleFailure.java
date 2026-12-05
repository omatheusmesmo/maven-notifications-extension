package dev.omatheusmesmo.maven.notifications;

import java.util.Optional;

public record ModuleFailure(String module, Optional<String> goal, boolean testFailure) {
}
