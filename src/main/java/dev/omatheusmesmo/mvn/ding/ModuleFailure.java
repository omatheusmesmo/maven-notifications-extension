package dev.omatheusmesmo.mvn.ding;

import java.util.Optional;

public record ModuleFailure(String module, Optional<String> goal, boolean testFailure) {
}
