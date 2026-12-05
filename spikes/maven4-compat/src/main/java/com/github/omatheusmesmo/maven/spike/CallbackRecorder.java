package com.github.omatheusmesmo.maven.spike;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public final class CallbackRecorder {

    private static final String OUTPUT_PROPERTY = "spike.callbacks.file";

    private CallbackRecorder() {
    }

    public static void record(String callback) {
        String line = callback + System.lineSeparator();
        System.out.print("[SPIKE] " + line);
        String output = System.getProperty(OUTPUT_PROPERTY);
        if (output != null && !output.isBlank()) {
            try {
                Files.writeString(
                        Path.of(output), line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException e) {
                throw new IllegalStateException("Unable to record spike callback", e);
            }
        }
    }
}
