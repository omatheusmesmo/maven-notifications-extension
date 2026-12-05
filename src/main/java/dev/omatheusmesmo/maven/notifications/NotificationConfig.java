package dev.omatheusmesmo.maven.notifications;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

public record NotificationConfig(
        NotificationMode mode,
        boolean sound,
        Optional<Duration> slowBuildThreshold,
        Map<String, AgentPolicy> agentPolicies) {

    public NotificationConfig {
        agentPolicies = Map.copyOf(agentPolicies);
    }

    public static NotificationConfig defaults() {
        return new NotificationConfig(NotificationMode.AUTO, true, Optional.empty(), Map.of());
    }

    public AgentPolicy policyFor(String agent) {
        return agentPolicies.getOrDefault(agent, AgentPolicy.DESKTOP_OFF);
    }
}
