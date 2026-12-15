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
    /** The font draws, but not the letters from A to Z, so most text of the game stays as it is. Known only of a font that loaded. */
    public final boolean withoutLetters;

    public LayerStatus(State state, FontEntry entry, String message) {
        this(state, entry, message, null, false);
    }

    LayerStatus(State state, FontEntry entry, String message, Reason reason) {
        this(state, entry, message, reason, false);
    }

    private LayerStatus(State state, FontEntry entry, String message, Reason reason, boolean withoutLetters) {
        this.state = state;
        this.entry = entry;
        this.message = message;
        this.reason = reason;
        this.withoutLetters = withoutLetters;
    }

    /** Neither a font that draws nor one that loads. */
    public boolean hasProblem() { return state != State.OK && state != State.LOADING; }

    static LayerStatus loaded(FontEntry entry, OpenFont font) {
        return new LayerStatus(State.OK, entry, null, null, !font.hasLetters());
    }
}
