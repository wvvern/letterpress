package dev.letterpress.core.text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Text in the places where players see it: the chat, the tooltip of an item and the scoreboard, with the distances and the colors of the game.
 * What has no room is left out.
 */
final class GameScene {
    private static final String CODE = String.valueOf(LegacyText.SECTION), RED = CODE + "c";
    private static final String ENGLISH = "<Steve> The quick brown fox", ANSWER = "gg, rematch?";
    private static final List<String> ITEM = Arrays.asList(CODE + "bDiamond Sword", CODE + "7Sharpness V", CODE + "2 7 Attack Damage");
    private static final String BOARD = CODE + "e" + CODE + "lPoints";
    private static final List<String> TEAMS = Arrays.asList(CODE + "cRed", CODE + "9Blue");
    private static final List<String> POINTS = Arrays.asList("128", "96");

    private static final int GROUND = 0xFF3E4550, LINE = 9, LOW = 50;
    /** Around the parts and between them. Above and below them is at least the small one. */
    private static final int MARGIN = 8, SMALL_MARGIN = 6;
    private static final int CHAT_GROUND = 0x80000000, CHAT_EDGE = 4, LEAST_CHAT = 110, MOST_CHAT = 320;
    private static final int TIP_GROUND = 0xF0100010, TIP_BORDER = 0x505000FF, TIP_BORDER_END = 0x5028007F, TIP_EDGE = 4, TIP_LINE = 10, TIP_GAP = 2;
    private static final int BOARD_GROUND = 0x4D000000, BOARD_TITLE = 0x66000000, BOARD_EDGE = 2;

    private final SamplePainter painter;
    private final int width, height, room, margin;

    private GameScene(SamplePainter painter, int width, int height) {
        this.painter = painter;
        this.width = width;
        this.height = height;
        this.room = height - 2 * SMALL_MARGIN;
        this.margin = height < LOW ? SMALL_MARGIN : MARGIN;
    }

    /** other: a text in the language of a font that does not write English, or null. */
    static List<String> chat(String other) {
        return Arrays.asList(ENGLISH, "<Alex> " + (other == null ? ANSWER : other), CODE + "7" + CODE + "o[Steve: Set the time to 1000]");
    }

    /** Every text in it. */
    static List<String> texts(String other) {
        List<String> all = new ArrayList<String>(chat(other));
        all.addAll(ITEM);
        all.add(BOARD);
        all.addAll(TEAMS);
        all.addAll(POINTS);
        return all;
    }

    static void draw(SamplePainter painter, String other, int width, int height) { new GameScene(painter, width, height).draw(other); }

    private void draw(String other) {
        painter.fill(0, 0, width + 1, height + 1, GROUND);
        int end = width - margin, board = boardWidth();
        if (end - board - 2 * margin >= LEAST_CHAT) {
            board(end - board, board);
            end -= board + margin;
        }
        int tip = widest(ITEM) + 2 * TIP_EDGE;
        if (end - tip - 2 * margin >= LEAST_CHAT) {
            tip(end - tip, tip);
            end -= tip + margin;
        }
        chat(chat(other), Math.min(end - margin, MOST_CHAT));
    }

    private int widest(List<String> lines) {
        int widest = 0;
        for (String line : lines) widest = Math.max(widest, painter.widthOf(line));
        return widest;
    }

    /** The newest lines stay, as in the game. */
    private void chat(List<String> messages, int w) {
        List<String> lines = new ArrayList<String>();
        for (String message : messages) wrap(message, w - 2 * CHAT_EDGE, lines);
        int count = Math.min(lines.size(), Math.max(1, room / LINE)), top = (height - count * LINE) / 2;
        painter.fill(margin, top, w, count * LINE, CHAT_GROUND);
        for (int i = 0; i < count; i++) painter.text(lines.get(lines.size() - count + i), margin + CHAT_EDGE, top + i * LINE + 1, true);
    }

    private void wrap(String message, int room, List<String> lines) {
        int codes = 0;
        while (message.startsWith(CODE, codes)) codes += 2;
        String rest = message;
        while (true) {
            int end = painter.lineBreak(rest, room);
            lines.add(rest.substring(0, end));
            if (end >= rest.length()) return;
            rest = message.substring(0, codes) + rest.substring(rest.charAt(end) == ' ' ? end + 1 : end);
        }
    }

    private void tip(int x, int w) {
        int count = Math.min(ITEM.size(), (room - 2 * TIP_EDGE) / TIP_LINE);
        if (count < 1) return;
        int h = count * TIP_LINE + 2 * TIP_EDGE, y = (height - h) / 2;
        painter.fill(x + 1, y, w - 2, 1, TIP_GROUND);
        painter.fill(x, y + 1, w, h - 2, TIP_GROUND);
        painter.fill(x + 1, y + h - 1, w - 2, 1, TIP_GROUND);
        painter.fill(x + 1, y + 1, w - 2, 1, TIP_BORDER);
        painter.fill(x + 1, y + 2, 1, h - 4, TIP_BORDER, TIP_BORDER_END);
        painter.fill(x + w - 2, y + 2, 1, h - 4, TIP_BORDER, TIP_BORDER_END);
        painter.fill(x + 1, y + h - 2, w - 2, 1, TIP_BORDER_END);
        for (int i = 0; i < count; i++) painter.text(ITEM.get(i), x + TIP_EDGE, y + TIP_EDGE + i * TIP_LINE + (i > 0 ? TIP_GAP : 0), true);
    }

    /** The numbers end where its ground ends. */
    private int boardWidth() {
        int widest = painter.widthOf(BOARD), colon = painter.widthOf(": ");
        for (int i = 0; i < TEAMS.size(); i++) widest = Math.max(widest, painter.widthOf(TEAMS.get(i)) + colon + painter.widthOf(POINTS.get(i)));
        return widest + BOARD_EDGE;
    }

    private void board(int x, int w) {
        int count = Math.min(TEAMS.size(), (room - 1) / LINE - 1);
        if (count < 1) return;
        int rows = (height - (count + 1) * LINE - 1) / 2 + LINE;
        painter.fill(x, rows - LINE, w, LINE, BOARD_TITLE);
        painter.fill(x, rows, w, count * LINE + 1, BOARD_GROUND);
        painter.text(BOARD, x + (w + BOARD_EDGE - painter.widthOf(BOARD)) / 2, rows - LINE + 1, false);
        for (int i = 0; i < count; i++) {
            String points = RED + POINTS.get(i);
            painter.text(TEAMS.get(i), x + BOARD_EDGE, rows + i * LINE + 1, false);
            painter.text(points, x + w - painter.widthOf(points), rows + i * LINE + 1, false);
        }
    }
}
