package dev.letterpress.core.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

public final class Layer {
    private static final AtomicInteger IDS = new AtomicInteger();

    // Names this layer while the game runs, also after a change, a move or Undo. It is not in the file and does not count in equals.
    public final int id;
    public final String font;
    public final Tuning tuning;
    public final List<Range> ranges;
    final Map<String, Object> kept;

    public Layer(String font, Tuning tuning, List<Range> ranges) {
        this(font, tuning, ranges, Collections.<String, Object>emptyMap());
    }

    Layer(String font, Tuning tuning, List<Range> ranges, Map<String, Object> kept) {
        this(IDS.incrementAndGet(), font, tuning, ranges, kept);
    }

    private Layer(int id, String font, Tuning tuning, List<Range> ranges, Map<String, Object> kept) {
        this.id = id;
        this.font = font.trim();
        this.tuning = tuning;
        this.ranges = ranges == null || ranges.isEmpty() ? Collections.<Range>emptyList()
                : Collections.unmodifiableList(new ArrayList<Range>(ranges));
        this.kept = kept;
    }

    public Layer(String font) {
        this(font, Tuning.DEFAULT, null);
    }

    /** The same font with the same settings, as another layer. */
    public Layer copy() { return new Layer(font, tuning, ranges, kept); }

    public Layer withFont(String value) { return new Layer(id, value, tuning, ranges, ConfigCodec.without(kept, "font")); }

    public Layer withTuning(Tuning value) {
        Map<String, Object> before = ConfigCodec.tuning(tuning), stillKept = kept;
        for (Map.Entry<String, Object> now : ConfigCodec.tuning(value).entrySet()) {
            if (!now.getValue().equals(before.get(now.getKey()))) stillKept = ConfigCodec.without(stillKept, now.getKey());
        }
        return new Layer(id, font, value, ranges, stillKept);
    }

    Layer withId(int value) { return new Layer(value, font, tuning, ranges, kept); }

    public boolean takes(int codePoint) {
        boolean rangesNotUnderstood = kept.containsKey("ranges");
        if (ranges.isEmpty()) return !rangesNotUnderstood;
        for (Range range : ranges) if (range.contains(codePoint)) return true;
        return false;
    }

    /** The ranges that the file limits this font to, as the player can read them, or "" for a font without limits. */
    public String characters() {
        List<String> parts = new ArrayList<String>();
        for (Range range : ranges) parts.add(range.toString());
        Object other = kept.get("ranges");
        if (other instanceof ConfigCodec.OtherItems) for (Object item : ((ConfigCodec.OtherItems) other).values()) parts.add(String.valueOf(item));
        else if (other != null) parts.add(String.valueOf(other));
        return String.join(", ", parts);
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Layer)) return false;
        Layer other = (Layer) o;
        return font.equals(other.font) && tuning.equals(other.tuning) && ranges.equals(other.ranges)
                && kept.equals(other.kept);
    }

    @Override
    public int hashCode() {
        return Objects.hash(font, tuning, ranges, kept);
    }
}
