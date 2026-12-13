package dev.letterpress.core.font;

final class CodePointCache<T> {
    interface Maker<T> {
        T make(int codePoint, int style);
    }

    private static final int PAGE_BITS = 8, PAGE_SIZE = 1 << PAGE_BITS;
    private static final int PAGES = Character.MAX_CODE_POINT + 1 >> PAGE_BITS;
    private static final Object NONE = new Object();

    private final Maker<T> maker;
    private final Object[][][] slots = new Object[GlyphSet.STYLES][][];

    CodePointCache(Maker<T> maker) {
        this.maker = maker;
    }

    // Reads take no lock: T has only final fields, so a thread sees a slot as empty or as a whole value.
    @SuppressWarnings("unchecked")
    T get(int codePoint, int style) {
        int s = style & GlyphSet.STYLES - 1;
        Object[][] pages = slots[s];
        Object[] page = pages == null ? null : pages[codePoint >> PAGE_BITS];
        Object found = page == null ? null : page[codePoint & PAGE_SIZE - 1];
        if (found == null) found = makeOnce(codePoint, s);
        return found == NONE ? null : (T) found;
    }

    private synchronized Object makeOnce(int codePoint, int style) {
        Object[][] pages = slots[style];
        if (pages == null) slots[style] = pages = new Object[PAGES][];
        Object[] page = pages[codePoint >> PAGE_BITS];
        if (page == null) pages[codePoint >> PAGE_BITS] = page = new Object[PAGE_SIZE];
        Object made = page[codePoint & PAGE_SIZE - 1];
        if (made == null) {
            made = maker.make(codePoint, style);
            if (made == null) made = NONE;
            page[codePoint & PAGE_SIZE - 1] = made;
        }
        return made;
    }
}
