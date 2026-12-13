package dev.letterpress.core.font;

public final class LayerStatus {
    public enum State { LOADING, OK, NOT_FOUND, BLOCKED, FAILED }

    public static final LayerStatus LOADING = new LayerStatus(State.LOADING, null, null);

    public final State state;
    public final FontEntry entry;
    public final String message;

    public LayerStatus(State state, FontEntry entry, String message) {
        this.state = state;
        this.entry = entry;
        this.message = message;
    }
}
