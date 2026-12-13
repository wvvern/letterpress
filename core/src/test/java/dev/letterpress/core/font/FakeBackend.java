package dev.letterpress.core.font;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

final class FakeBackend implements FontBackend {
    static final Face BROKEN = new FakeFace();

    private final List<FontEntry> entries = new ArrayList<FontEntry>();
    private final Map<String, Face> faces = new HashMap<String, Face>();
    private final Map<String, String> rejected = new HashMap<String, String>();
    final AtomicInteger scans = new AtomicInteger(), opens = new AtomicInteger(), looks = new AtomicInteger();
    final List<String> opened = Collections.synchronizedList(new ArrayList<String>());
    final List<String> guardFileAtEachOpen = Collections.synchronizedList(new ArrayList<String>());
    volatile boolean filesChanged;
    volatile File guardFile;
    volatile CountDownLatch gate;
    volatile CountDownLatch entered;

    FakeBackend font(String face, Face font) {
        return font(face, face, null, font);
    }

    FakeBackend font(String face, String family, String fileName, Face font) {
        entries.add(new FontEntry(face, family, fileName, face.contains("Bold"), face.contains("Italic")));
        faces.put(face, font);
        return this;
    }

    FakeBackend reject(String fileName, String reason) {
        rejected.put(fileName, reason);
        return this;
    }

    @Override
    public boolean filesChanged() {
        looks.incrementAndGet();
        return filesChanged;
    }

    @Override
    public Catalog scan() {
        filesChanged = false;
        scans.incrementAndGet();
        List<FontEntry> fresh = new ArrayList<FontEntry>();
        for (FontEntry e : entries) fresh.add(new FontEntry(e.face, e.family, e.fileName, e.bold, e.italic));
        return new Catalog(fresh, rejected);
    }

    @Override
    public Face open(FontEntry entry) throws IOException {
        opens.incrementAndGet();
        opened.add(entry.face);
        File guard = guardFile;
        if (guard != null) guardFileAtEachOpen.add(guard.isFile() ? new String(Files.readAllBytes(guard.toPath()), StandardCharsets.UTF_8) : "");
        CountDownLatch wait = gate;
        if (wait != null) {
            if (entered != null) entered.countDown();
            try {
                if (!wait.await(10, TimeUnit.SECONDS)) throw new IOException("the test left the gate closed");
            } catch (InterruptedException e) {
                throw new IOException(e);
            }
        }
        Face face = faces.get(entry.face);
        if (face == null) throw new IOException("no such font");
        if (face == BROKEN) throw new IllegalStateException("broken font");
        return face;
    }

}
