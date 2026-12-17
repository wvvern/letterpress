package dev.letterpress.core.config;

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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** The files in settings/ are as that version wrote them. Nobody changes them. */
class ReleasedFilesTest {
    @Test
    void theFileOfTheFirstReleaseStaysTheSameWithoutTheKeyThatMovedToTheGame() throws IOException, URISyntaxException {
        URL file = ReleasedFilesTest.class.getResource("/settings/0.1.0.json");
        assertNotNull(file);
        String json = new String(Files.readAllBytes(Paths.get(file.toURI())), StandardCharsets.UTF_8);
        List<String> problems = new ArrayList<String>();
        Config config = ConfigCodec.decode(json, problems::add);
        assertEquals(Collections.emptyList(), problems);
        assertEquals("Inter Bold", config.layers.get(0).font);
        assertEquals(-0.25f, config.layers.get(0).tuning.baseline);
        assertEquals(json.replace("\"settings\": \"F8\", ", ""), ConfigCodec.encode(config));
    }
}
