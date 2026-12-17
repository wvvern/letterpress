package dev.letterpress.core.dev;

final class FrameRegion {
    static final FrameRegion MIDDLE = new FrameRegion(40, 40, 60, 60);

    private final double leftPercent, topPercent, rightPercent, bottomPercent;

    private FrameRegion(double leftPercent, double topPercent, double rightPercent, double bottomPercent) {
        this.leftPercent = leftPercent;
        this.topPercent = topPercent;
        this.rightPercent = rightPercent;
        this.bottomPercent = bottomPercent;
    }

    static FrameRegion parse(String text) {
        if (text.trim().isEmpty()) return MIDDLE;
        String[] words = text.trim().split("\\s+");
        if (words.length != 4) throw new IllegalArgumentException("keepframe [<left> <top> <right> <bottom>] in percent of the frame");
        FrameRegion region = new FrameRegion(Double.parseDouble(words[0]), Double.parseDouble(words[1]), Double.parseDouble(words[2]),
                Double.parseDouble(words[3]));
        if (!region.insideFrame()) throw new IllegalArgumentException("not a part of the frame: " + text.trim());
        return region;
    }

    private boolean insideFrame() {
        return 0 <= leftPercent && leftPercent < rightPercent && rightPercent <= 100 && 0 <= topPercent && topPercent < bottomPercent
                && bottomPercent <= 100;
    }

    int[] cut(int[] argb, int width, int height) {
        int left = Math.min(width - 1, (int) (width * leftPercent / 100)), top = Math.min(height - 1, (int) (height * topPercent / 100));
        int cutWidth = Math.max(1, Math.min(width, (int) (width * rightPercent / 100)) - left);
        int cutHeight = Math.max(1, Math.min(height, (int) (height * bottomPercent / 100)) - top);
        int[] cut = new int[cutWidth * cutHeight];
        for (int row = 0; row < cutHeight; row++) System.arraycopy(argb, (top + row) * width + left, cut, row * cutWidth, cutWidth);
        return cut;
    }
}
