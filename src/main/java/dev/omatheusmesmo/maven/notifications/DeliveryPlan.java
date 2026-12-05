package dev.omatheusmesmo.maven.notifications;

import java.util.Optional;

public record DeliveryPlan(boolean desktop, boolean terminal, boolean sound) {

    private static final DeliveryPlan SILENT = new DeliveryPlan(false, false, false);

    public static DeliveryPlan of(NotificationConfig config, Optional<String> agent) {
        return switch (config.mode()) {
            case OFF -> SILENT;
            case ON -> withDesktop(config);
            case AUTO -> agent.map(config::policyFor)
                    .map(policy -> switch (policy) {
                        case ON -> withDesktop(config);
                        case OFF -> SILENT;
                        case DESKTOP_OFF -> new DeliveryPlan(false, true, false);
                    })
                    .orElseGet(() -> withDesktop(config));
        };
    }

    public boolean silent() {
        return !desktop && !terminal;
    }

    private static DeliveryPlan withDesktop(NotificationConfig config) {
        return new DeliveryPlan(true, true, config.sound());
    }
}
