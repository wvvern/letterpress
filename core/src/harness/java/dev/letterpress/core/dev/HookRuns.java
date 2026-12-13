package dev.letterpress.core.dev;

import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

public final class HookRuns {
    // A mixin can run before the core starts the harness, so these runs count from the start of the game.
    public static final HookRuns GAME = new HookRuns();

    private final Map<String, LongAdder> runs = new ConcurrentHashMap<>();

    HookRuns() {}

    public void count(String hook) {
        runs.computeIfAbsent(hook, name -> new LongAdder()).increment();
    }

    String line() {
        StringBuilder line = new StringBuilder("hooks:");
        for (String hook : new TreeSet<>(runs.keySet())) line.append(' ').append(hook).append('=').append(runs.get(hook).sum());
        return line.toString();
    }
}
