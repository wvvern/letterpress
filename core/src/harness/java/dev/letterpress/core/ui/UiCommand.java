package dev.letterpress.core.ui;

public final class UiCommand {
    enum Kind { CLICK, REAL_CLICK, SCROLL, EXPECT_FIELD, PARK_POINTER }

    final Kind kind;
    final String target;
    final String fieldText;
    final int wheelSteps;

    private UiCommand(Kind kind, String target, String fieldText, int wheelSteps) {
        this.kind = kind;
        this.target = target;
        this.fieldText = fieldText;
        this.wheelSteps = wheelSteps;
    }

    public static UiCommand parse(String line) {
        String[] words = line.split(" ", 2);
        String rest = words.length < 2 ? "" : words[1];
        switch (words[0]) {
            case "click": return new UiCommand(Kind.CLICK, label(rest, "click"), "", 0);
            case "realclick": return new UiCommand(Kind.REAL_CLICK, label(rest, "realclick"), "", 0);
            case "scroll": return scroll(rest.split(" ", 2));
            case "expect": return expectField(rest.split(" ", 2));
            case "pointer": return new UiCommand(Kind.PARK_POINTER, "", "", 0);
            default: throw new IllegalArgumentException("unknown ui command: " + line);
        }
    }

    private static String label(String text, String verb) {
        if (text.isEmpty()) throw new IllegalArgumentException("ui " + verb + " <label>");
        return text;
    }

    private static UiCommand scroll(String[] stepsAndLabel) {
        if (stepsAndLabel.length < 2) throw new IllegalArgumentException("ui scroll <steps> <label>");
        return new UiCommand(Kind.SCROLL, stepsAndLabel[1], "", Integer.parseInt(stepsAndLabel[0]));
    }

    private static UiCommand expectField(String[] idAndText) {
        if (idAndText[0].isEmpty()) throw new IllegalArgumentException("ui expect <field id> [<text>]");
        return new UiCommand(Kind.EXPECT_FIELD, idAndText[0], idAndText.length < 2 ? "" : idAndText[1], 0);
    }
}
