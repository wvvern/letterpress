package dev.letterpress.core;

import dev.letterpress.core.font.LayerStatus;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WordsTest {
    private static final Pattern ENTRY = Pattern.compile("  \"(letterpress(?:\\.[a-z_]+)+)\": \"[^\"]*[^\" ]\",?");

    @Test
    void everyTextHasAKeyOfTheModAndTheyAreInOrder() throws IOException, URISyntaxException {
        URL file = WordsTest.class.getResource("/assets/letterpress/lang/en_us.json");
        assertNotNull(file);
        List<String> lines = Files.readAllLines(Paths.get(file.toURI()), StandardCharsets.UTF_8), keys = new ArrayList<String>();
        for (String line : lines.subList(1, lines.size() - 1)) {
            Matcher entry = ENTRY.matcher(line);
            assertTrue(entry.matches(), line);
            assertTrue(!keys.contains(entry.group(1)), line);
            keys.add(entry.group(1));
        }
        List<String> sorted = new ArrayList<String>(keys);
        Collections.sort(sorted);
        assertEquals(sorted, keys);
    }

    @Test
    void everyTextIsUsedAndEveryReasonHasOne() throws IOException {
        String code = "";
        for (String file : Arrays.asList("FontMenu", "FontPages")) {
            code += new String(Files.readAllBytes(Paths.get("src/main/java/dev/letterpress/core/menu/" + file + ".java")), StandardCharsets.UTF_8);
        }
        List<String> reasons = new ArrayList<String>();
        for (LayerStatus.Reason reason : LayerStatus.Reason.values()) reasons.add("letterpress.reason." + reason.name().toLowerCase(Locale.ROOT));
        for (String line : Files.readAllLines(Paths.get("src/main/resources/assets/letterpress/lang/en_us.json"), StandardCharsets.UTF_8)) {
            Matcher entry = ENTRY.matcher(line);
            if (!entry.matches() || reasons.remove(entry.group(1))) continue;
            assertTrue(code.contains('"' + entry.group(1).substring("letterpress.".length()) + '"'), line);
        }
        assertEquals(Collections.emptyList(), reasons);
    }
}
