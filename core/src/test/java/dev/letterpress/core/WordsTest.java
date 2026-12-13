package dev.letterpress.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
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
}
