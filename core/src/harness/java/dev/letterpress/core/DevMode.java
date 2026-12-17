package dev.letterpress.core;

import dev.letterpress.core.dev.Harness;
import dev.letterpress.core.dev.HookRuns;

import java.io.File;

public final class DevMode {
    private static final String DIR = System.getProperty("letterpress.harness", "").trim();
    private static final boolean ENABLED = !DIR.isEmpty();
    private static volatile DevHooks hooks = DevHooks.NONE;

    private DevMode() {}

    public static boolean enabled() {
        return ENABLED;
    }

    public static DevHooks hooks() {
        return hooks;
    }

    public static void hookRan(String hook) {
        if (ENABLED) HookRuns.GAME.count(hook);
    }

    static void install(Letterpress letterpress) {
        if (ENABLED) hooks = Harness.start(letterpress, new File(DIR));
    }
}
