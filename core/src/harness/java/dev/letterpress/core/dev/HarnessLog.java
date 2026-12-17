package dev.letterpress.core.dev;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;

public final class HarnessLog {
    static final String FAIL_PREFIX = "! ";

    private static volatile File file;

    private HarnessLog() {}

    static void open(File dir) {
        file = new File(dir, "log.txt");
    }

    public static void log(String line) {
        File to = file;
        if (to != null) append(to, line + System.lineSeparator());
    }

    public static void fail(String reason) {
        log(FAIL_PREFIX + reason);
    }

    static String number(float value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    private static synchronized void append(File to, String text) {
        try {
            Files.write(to.toPath(), text.getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
        }
    }
}
