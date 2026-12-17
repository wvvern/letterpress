package dev.letterpress.core.text;

import dev.letterpress.core.font.GlyphSet;

import java.util.ArrayList;
import java.util.List;

final class GameWrapping {
    static final class Component {
        final String format, text;

        Component(String format, String text) {
            this.format = format;
            this.text = text;
        }
    }

    private static final int ENDLESS = 1000;
    private static final String COLOR_CODES = "0123456789abcdefABCDEF", STYLE_CODES = "klmnorKLMNOR";
    private static final String RESET = LegacyText.SECTION + "r";

    private final GlyphSet glyphs;
    private final LegacyText.Host host;

    GameWrapping(GlyphSet glyphs, LegacyText.Host host) {
        this.glyphs = glyphs;
        this.host = host;
    }

    static String getFormattedText(List<Component> siblings) {
        StringBuilder text = new StringBuilder();
        for (Component sibling : siblings) text.append(sibling.format).append(sibling.text).append(RESET);
        return text.toString();
    }

    static String getUnformattedText(List<Component> siblings) {
        StringBuilder text = new StringBuilder();
        for (Component sibling : siblings) text.append(sibling.text);
        return text.toString();
    }

    List<List<Component>> splitText(List<Component> components, int maxWidth, boolean dropSpaceAtBreak) {
        int lineWidth = 0;
        List<Component> line = new ArrayList<Component>();
        List<List<Component>> lines = new ArrayList<List<Component>>();
        List<Component> queue = new ArrayList<Component>(components);
        for (int j = 0; j < queue.size(); j++) {
            if (queue.size() > components.size() + ENDLESS) throw new AssertionError("splitText does not end");
            Component component = queue.get(j);
            String unformatted = component.text;
            boolean lineEnds = false;
            if (unformatted.contains("\n")) {
                int newline = unformatted.indexOf('\n');
                queue.add(j + 1, new Component(component.format, unformatted.substring(newline + 1)));
                unformatted = unformatted.substring(0, newline + 1);
                lineEnds = true;
            }
            String text = component.format + unformatted;
            String piece = text.endsWith("\n") ? text.substring(0, text.length() - 1) : text;
            int pieceWidth = stringWidth(piece);
            if (lineWidth + pieceWidth > maxWidth) {
                String head = LegacyText.trim(glyphs, host, text, maxWidth - lineWidth, false);
                String rest = head.length() < text.length() ? text.substring(head.length()) : null;
                if (rest != null && rest.length() > 0) {
                    int space = head.lastIndexOf(" ");
                    if (space >= 0 && stringWidth(text.substring(0, space)) > 0) {
                        head = text.substring(0, space);
                        if (dropSpaceAtBreak) space++;
                        rest = text.substring(space);
                    } else if (lineWidth > 0 && !text.contains(" ")) {
                        head = "";
                        rest = text;
                    }
                    queue.add(j + 1, new Component(component.format, getFormatFromString(head) + rest));
                }
                pieceWidth = stringWidth(head);
                piece = head;
                lineEnds = true;
            }
            if (lineWidth + pieceWidth <= maxWidth) {
                lineWidth += pieceWidth;
                line.add(new Component(component.format, piece));
            } else {
                lineEnds = true;
            }
            if (lineEnds) {
                lines.add(line);
                lineWidth = 0;
                line = new ArrayList<Component>();
            }
        }
        lines.add(line);
        return lines;
    }

    String wrapFormattedStringToWidth(String text, int wrapWidth) {
        return wrap(text, wrapWidth, 0);
    }

    private String wrap(String text, int wrapWidth, int depth) {
        if (depth > ENDLESS) throw new AssertionError("wrapFormattedStringToWidth does not end");
        int end = LegacyText.lineBreak(glyphs, host, text, wrapWidth);
        if (text.length() <= end) return text;
        String line = text.substring(0, end);
        char atBreak = text.charAt(end);
        boolean dropped = atBreak == ' ' || atBreak == '\n';
        return line + "\n" + wrap(getFormatFromString(line) + text.substring(end + (dropped ? 1 : 0)), wrapWidth, depth + 1);
    }

    private int stringWidth(String text) {
        return LegacyText.stringWidth(glyphs, host, text);
    }

    private static String getFormatFromString(String text) {
        String format = "";
        int i = -1;
        while ((i = text.indexOf(LegacyText.SECTION, i + 1)) != -1) {
            if (i >= text.length() - 1) continue;
            char code = text.charAt(i + 1);
            if (COLOR_CODES.indexOf(code) >= 0) {
                format = String.valueOf(LegacyText.SECTION) + code;
            } else if (STYLE_CODES.indexOf(code) >= 0) {
                format = format + LegacyText.SECTION + code;
            }
        }
        return format;
    }
}
