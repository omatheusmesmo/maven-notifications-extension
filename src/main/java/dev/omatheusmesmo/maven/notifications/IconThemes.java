package dev.omatheusmesmo.maven.notifications;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Tells whether the installed icon themes provide a named icon. Only the usual locations are checked, because walking
 * whole themes would cost more than the build overhead budget allows.
 */
final class IconThemes {

    private static final Logger LOGGER = LoggerFactory.getLogger(IconThemes.class);
    private static final List<String> LOCATIONS = List.of(
            "scalable/status", "scalable/emblems", "48x48/status", "48x48/emblems", "48x48/legacy",
            "status/48", "status/64", "status/22", "emblems/48", "emblems/22");
    private static final List<String> EXTENSIONS = List.of(".svg", ".png");

    private final List<Path> dataDirectories;

    IconThemes(List<Path> dataDirectories) {
        this.dataDirectories = dataDirectories;
    }

    boolean provides(String icon) {
        return dataDirectories.stream()
                .map(directory -> directory.resolve("icons"))
                .filter(Files::isDirectory)
                .anyMatch(icons -> anyThemeProvides(icons, icon));
    }

    private static boolean anyThemeProvides(Path icons, String icon) {
        try (Stream<Path> themes = Files.list(icons)) {
            return themes.anyMatch(theme -> LOCATIONS.stream()
                    .anyMatch(location -> EXTENSIONS.stream()
                            .anyMatch(extension ->
                                    Files.exists(theme.resolve(location).resolve(icon + extension)))));
        } catch (IOException e) {
            LOGGER.debug("Unable to list the icon themes in {}", icons, e);
            return false;
        }
    }
}
