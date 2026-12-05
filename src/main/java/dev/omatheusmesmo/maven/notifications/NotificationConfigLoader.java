package dev.omatheusmesmo.maven.notifications;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.function.Function;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class NotificationConfigLoader {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationConfigLoader.class);
    private static final String AGENT_PREFIX = "notifications.agents.";

    private static final Setting MODE = new Setting("notifications.mode", "MVN_NOTIFICATIONS_MODE");
    private static final Setting SOUND = new Setting("notifications.sound", "MVN_NOTIFICATIONS_SOUND");
    private static final Setting SLOW_BUILD =
            new Setting("notifications.slow-build-threshold", "MVN_NOTIFICATIONS_SLOW_BUILD_THRESHOLD");

    private final Properties file;
    private final Map<String, String> environment;
    private final Properties userProperties;

    private NotificationConfigLoader(Properties file, Map<String, String> environment, Properties userProperties) {
        this.file = file;
        this.environment = environment;
        this.userProperties = userProperties;
    }

    public static NotificationConfig load(Path file, Map<String, String> environment, Properties userProperties) {
        return new NotificationConfigLoader(read(file), environment, userProperties).resolve();
    }

    private NotificationConfig resolve() {
        NotificationConfig defaults = NotificationConfig.defaults();
        return new NotificationConfig(
                setting(MODE, value -> parseEnum(NotificationMode.class, value)).orElse(defaults.mode()),
                setting(SOUND, NotificationConfigLoader::parseSwitch).orElse(defaults.sound()),
                setting(SLOW_BUILD, NotificationConfigLoader::parseThreshold),
                agentPolicies());
    }

    private <T> Optional<T> setting(Setting setting, Function<String, Optional<T>> parser) {
        return Stream.of(
                        userProperties.getProperty(setting.property()),
                        environment.get(setting.variable()),
                        file.getProperty(setting.property()))
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(value -> parse(setting.property(), value, parser))
                .flatMap(Optional::stream)
                .findFirst();
    }

    private Map<String, AgentPolicy> agentPolicies() {
        Map<String, AgentPolicy> policies = new HashMap<>();
        for (String key : file.stringPropertyNames()) {
            if (key.startsWith(AGENT_PREFIX)) {
                parse(key, file.getProperty(key).trim(), value -> parseEnum(AgentPolicy.class, value))
                        .ifPresent(policy -> policies.put(key.substring(AGENT_PREFIX.length()), policy));
            }
        }
        return policies;
    }

    private static <T> Optional<T> parse(String key, String value, Function<String, Optional<T>> parser) {
        Optional<T> parsed = parser.apply(value);
        if (parsed.isEmpty()) {
            LOGGER.debug("Ignoring invalid value '{}' for {}", value, key);
        }
        return parsed;
    }

    private static <E extends Enum<E>> Optional<E> parseEnum(Class<E> type, String value) {
        String name = value.toUpperCase(Locale.ROOT).replace('-', '_');
        return Stream.of(type.getEnumConstants())
                .filter(constant -> constant.name().equals(name))
                .findFirst();
    }

    private static Optional<Boolean> parseSwitch(String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "on" -> Optional.of(true);
            case "off" -> Optional.of(false);
            default -> Optional.empty();
        };
    }

    private static Optional<Duration> parseThreshold(String value) {
        try {
            return Optional.of(Duration.parse(value)).filter(duration -> !duration.isZero() && !duration.isNegative());
        } catch (DateTimeParseException e) {
            return Optional.empty();
        }
    }

    private static Properties read(Path path) {
        Properties properties = new Properties();
        if (!Files.isRegularFile(path)) {
            return properties;
        }
        try (Reader reader = Files.newBufferedReader(path)) {
            properties.load(reader);
        } catch (IOException | IllegalArgumentException e) {
            LOGGER.debug("Ignoring unreadable configuration file {}", path, e);
            return new Properties();
        }
        return properties;
    }

    private record Setting(String property, String variable) {
    }
}
