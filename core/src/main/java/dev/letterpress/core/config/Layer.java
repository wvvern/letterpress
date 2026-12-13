package dev.letterpress.core.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class Layer {
    public final String font;
    public final Tuning tuning;
    public final List<Range> ranges;

    public Layer(String font, Tuning tuning, List<Range> ranges) {
        this.font = font.trim();
        this.tuning = tuning;
        this.ranges = ranges == null || ranges.isEmpty() ? Collections.<Range>emptyList()
                : Collections.unmodifiableList(new ArrayList<Range>(ranges));
    }

    public Layer(String font) {
        this(font, Tuning.DEFAULT, null);
    }

    public Layer withFont(String value) { return new Layer(value, tuning, ranges); }

    public Layer withTuning(Tuning value) { return new Layer(font, value, ranges); }

    public boolean takes(int codePoint) {
        if (ranges.isEmpty()) return true;
        for (Range range : ranges) if (range.contains(codePoint)) return true;
        return false;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Layer)) return false;
        Layer other = (Layer) o;
        return font.equals(other.font) && tuning.equals(other.tuning) && ranges.equals(other.ranges);
    }

    @Override
    public int hashCode() {
        return Objects.hash(font, tuning, ranges);
    }
}
