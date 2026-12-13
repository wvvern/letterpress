package dev.letterpress.core.ui;

enum Icon {
    UP("...#...",
       "..###..",
       ".##.##.",
       "##...##"),
    DOWN("##...##",
         ".##.##.",
         "..###..",
         "...#..."),
    BACK("...##",
         "..##.",
         ".##..",
         "##...",
         ".##..",
         "..##.",
         "...##"),
    OPEN("##...",
         ".##..",
         "..##.",
         "...##",
         "..##.",
         ".##..",
         "##..."),
    CLOSE("##...##",
          ".##.##.",
          "..###..",
          ".##.##.",
          "##...##"),
    PLUS("...#...",
         "...#...",
         "...#...",
         "#######",
         "...#...",
         "...#...",
         "...#..."),
    SEARCH(".###...",
           "#...#..",
           "#...#..",
           "#...#..",
           ".###...",
           "....##.",
           ".....##");

    final int w, h;
    private final String[] rows;

    Icon(String... rows) {
        this.rows = rows;
        this.w = rows[0].length();
        this.h = rows.length;
    }

    void draw(Ui ui, int x, int y, int color) {
        for (int row = 0; row < h; row++) {
            String pixels = rows[row];
            for (int from = pixels.indexOf('#'); from >= 0; ) {
                int to = pixels.indexOf('.', from);
                if (to < 0) to = w;
                ui.fill(x + from, y + row, to - from, 1, color);
                from = pixels.indexOf('#', to);
            }
        }
    }
}
