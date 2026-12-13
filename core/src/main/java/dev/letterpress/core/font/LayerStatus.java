package dev.letterpress.core.font;

public final class LayerStatus {
    public enum State { LOADING, OK, NOT_FOUND, BLOCKED, FAILED }

    /** Why a font that is there does not draw. */
    public enum Reason { GAME_STOPPED, WEB_FONT, OLD_FORMAT, ONLY_PIXELS, TOO_LARGE, DAMAGED, IN_LOG }

    public static final LayerStatus LOADING = new LayerStatus(State.LOADING, null, null);

    public final State state;
    public final FontEntry entry;
    public final String message;
    // Null for a font that draws, loads or is not there.
    public final Reason reason;

    public LayerStatus(State state, FontEntry entry, String message) {
        this(state, entry, message, null);
    }

    LayerStatus(State state, FontEntry entry, String message, Reason reason) {
        this.state = state;
        this.entry = entry;
        this.message = message;
        this.reason = reason;
    }
}
