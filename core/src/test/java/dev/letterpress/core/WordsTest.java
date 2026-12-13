package dev.letterpress.core;

import dev.letterpress.core.font.Language;
import dev.letterpress.core.font.LayerStatus;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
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
    void everyTextIsUsedAndEveryReasonAndLanguageHasOne() throws IOException {
        StringBuilder code = new StringBuilder();
        try (DirectoryStream<Path> files = Files.newDirectoryStream(Paths.get("src/main/java/dev/letterpress/core/menu"))) {
            for (Path file : files) code.append(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
        }
        List<String> named = new ArrayList<String>();
        for (LayerStatus.Reason reason : LayerStatus.Reason.values()) named.add("letterpress.reason." + reason.name().toLowerCase(Locale.ROOT));
        for (Language language : Language.values()) named.add("letterpress.language." + language.name().toLowerCase(Locale.ROOT));
        for (String line : Files.readAllLines(Paths.get("src/main/resources/assets/letterpress/lang/en_us.json"), StandardCharsets.UTF_8)) {
            Matcher entry = ENTRY.matcher(line);
            if (!entry.matches() || named.remove(entry.group(1))) continue;
            assertTrue(code.indexOf('"' + entry.group(1).substring("letterpress.".length()) + '"') >= 0, line);
        }
        assertEquals(Collections.emptyList(), named);
    }
}
