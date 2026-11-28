package io.github.bpickering2108.remindme.core.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.bpickering2108.remindme.core.Reporter;
import io.github.bpickering2108.remindme.core.model.WorldData;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WorldStoreTest {

    private static final String KEY = "sp-Test%20World";
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-28T12:00:00Z"), ZoneOffset.UTC);

    @TempDir
    Path dir;

    private final List<String> warnings = Collections.synchronizedList(new ArrayList<>());
    private final Reporter reporter = new Reporter() {
        @Override
        public void info(String message) {
        }

        @Override
        public void warn(String message, Throwable error) {
            warnings.add(message);
        }
    };
    private WorldStore store;

    @AfterEach
    void closeStore() {
        if (store != null) {
            store.close();
        }
    }

    private WorldStore open(Duration debounce) {
        store = new WorldStore(dir, reporter, debounce, new WorldDataCodec(), CLOCK);
        return store;
    }

    private WorldStore open() {
        return open(Duration.ofMillis(20));
    }

    private Path main() {
        return dir.resolve(KEY + ".json");
    }

    private void writeMain(String text) throws IOException {
        Files.writeString(main(), text, StandardCharsets.UTF_8);
    }

    private List<String> fileNames() throws IOException {
        try (Stream<Path> files = Files.list(dir)) {
            return files.map(path -> path.getFileName().toString()).sorted().toList();
        }
    }

    @Test
    void missingFileGivesNewWritableNotebook() {
        LoadResult result = open().load(KEY);

        assertEquals(LoadResult.Status.NEW, result.status());
        assertTrue(result.writable());
        assertEquals(WorldData.empty(), result.data());
    }

    @Test
    void saveThenLoadRoundTrips() {
        WorldStore store = open();
        store.load(KEY);
        store.requestSave(KEY, TestData.full());
        store.flush();

        LoadResult result = open().load(KEY);

        assertEquals(LoadResult.Status.LOADED, result.status());
        assertEquals(TestData.full(), result.data());
    }

    @Test
    void createsDirectoryAndLeavesNoTempFile() throws IOException {
        Path nested = dir.resolve("notetoself").resolve("worlds");
        store = new WorldStore(nested, reporter, Duration.ZERO, new WorldDataCodec(), CLOCK);
        store.load(KEY);
        store.requestSave(KEY, TestData.full());
        store.flush();

        try (Stream<Path> files = Files.list(nested)) {
            assertEquals(List.of(KEY + ".json"), files.map(p -> p.getFileName().toString()).toList());
        }
    }

    @Test
    void secondSaveKeepsPreviousFileAsBackup() throws IOException {
        WorldStore store = open();
        store.load(KEY);
        store.requestSave(KEY, TestData.withGoal("first"));
        store.flush();
        store.requestSave(KEY, TestData.withGoal("second"));
        store.flush();

        assertEquals(List.of(KEY + ".json", KEY + ".json.bak"), fileNames());
        assertTrue(Files.readString(dir.resolve(KEY + ".json.bak")).contains("first"));
        assertTrue(Files.readString(main()).contains("second"));
    }

    @Test
    void corruptFileIsMovedAsideAndBackupLoaded() throws IOException {
        WorldStore store = open();
        store.load(KEY);
        store.requestSave(KEY, TestData.withGoal("good"));
        store.flush();
        store.requestSave(KEY, TestData.withGoal("newer"));
        store.flush();
        writeMain("{\"goal\": \"half writ");

        LoadResult result = open().load(KEY);

        assertEquals(LoadResult.Status.RECOVERED_FROM_BACKUP, result.status());
        assertTrue(result.writable());
        assertEquals("good", result.data().goal());
        assertTrue(fileNames().contains(KEY + ".json.corrupt-20261128-120000"));
        assertFalse(Files.exists(main()));
    }

    @Test
    void corruptFileWithoutBackupStartsFreshAndKeepsTheDamagedFile() throws IOException {
        writeMain("garbage");

        LoadResult result = open().load(KEY);

        assertEquals(LoadResult.Status.RECOVERED_FRESH, result.status());
        assertTrue(result.writable());
        assertEquals(WorldData.empty(), result.data());
        assertEquals(List.of(KEY + ".json.corrupt-20261128-120000"), fileNames());
        assertEquals("garbage", Files.readString(dir.resolve(KEY + ".json.corrupt-20261128-120000")));
        assertEquals(1, warnings.size());
    }

    @Test
    void corruptFileAndCorruptBackupBothKept() throws IOException {
        writeMain("garbage");
        Files.writeString(dir.resolve(KEY + ".json.bak"), "also garbage");

        LoadResult result = open().load(KEY);

        assertEquals(LoadResult.Status.RECOVERED_FRESH, result.status());
        assertEquals(List.of(KEY + ".json.bak.corrupt-20261128-120000", KEY + ".json.corrupt-20261128-120000"),
                fileNames());
    }

    @Test
    void repeatedCorruptionNeverOverwritesEarlierDamagedFiles() throws IOException {
        writeMain("first damage");
        open().load(KEY);
        store.close();
        writeMain("second damage");

        open().load(KEY);

        assertEquals("first damage", Files.readString(dir.resolve(KEY + ".json.corrupt-20261128-120000")));
        assertEquals("second damage", Files.readString(dir.resolve(KEY + ".json.corrupt-20261128-120000-2")));
    }

    @Test
    void newerVersionFileIsNeverOverwritten() throws IOException {
        String future = "{\"schemaVersion\": 99, \"goal\": \"from the future\"}";
        writeMain(future);
        WorldStore store = open();

        LoadResult result = store.load(KEY);
        store.requestSave(KEY, TestData.withGoal("would clobber"));
        store.flush();

        assertEquals(LoadResult.Status.FUTURE_VERSION, result.status());
        assertFalse(result.writable());
        assertEquals(future, Files.readString(main()));
        assertEquals(List.of(KEY + ".json"), fileNames());
    }

    @Test
    void saveWithoutLoadIsIgnored() {
        WorldStore store = open();

        store.requestSave(KEY, TestData.full());
        store.flush();

        assertFalse(Files.exists(main()));
        assertEquals(1, warnings.size());
    }

    @Test
    void migratedFileKeepsACopyOfTheOriginal() throws IOException {
        writeMain("{\"schemaVersion\": 1, \"goalText\": \"old format\"}");
        store = new WorldStore(dir, reporter, Duration.ZERO,
                new WorldDataCodec(List.of(MigrationTest.RENAME_GOAL), 2), CLOCK);

        LoadResult result = store.load(KEY);
        store.requestSave(KEY, result.data());
        store.flush();

        assertEquals(LoadResult.Status.MIGRATED, result.status());
        assertEquals("old format", result.data().goal());
        assertTrue(Files.readString(dir.resolve(KEY + ".json.v1")).contains("goalText"));
        assertTrue(Files.readString(main()).contains("\"schemaVersion\": 2"));
    }

    @Test
    void rapidSavesAreCoalesced() throws Exception {
        WorldStore store = open(Duration.ofMillis(200));
        store.load(KEY);

        for (int i = 0; i < 100; i++) {
            store.requestSave(KEY, TestData.withGoal("edit " + i));
        }
        Thread.sleep(600);

        assertEquals(1, store.completedWrites());
        assertEquals("edit 99", open().load(KEY).data().goal());
    }

    @Test
    void debouncedSaveHappensWithoutFlush() throws Exception {
        WorldStore store = open(Duration.ofMillis(10));
        store.load(KEY);
        store.requestSave(KEY, TestData.withGoal("background"));

        for (int i = 0; i < 200 && store.completedWrites() == 0; i++) {
            Thread.sleep(10);
        }

        assertEquals(1, store.completedWrites());
        assertTrue(Files.readString(main()).contains("background"));
    }

    @Test
    void concurrentSaveRequestsAreSafe() throws Exception {
        WorldStore store = open(Duration.ofMillis(1));
        store.load(KEY);
        int threads = 8;
        int savesPerThread = 200;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        for (int t = 0; t < threads; t++) {
            int thread = t;
            futures.add(pool.submit(() -> {
                start.await();
                for (int i = 0; i < savesPerThread; i++) {
                    store.requestSave(KEY, TestData.withGoal("thread " + thread + " save " + i));
                    if (i % 50 == 0) {
                        store.flush();
                    }
                }
                return null;
            }));
        }
        start.countDown();
        for (Future<?> future : futures) {
            future.get();
        }
        pool.shutdown();
        store.requestSave(KEY, TestData.withGoal("final"));
        store.flush();

        assertTrue(warnings.isEmpty(), warnings.toString());
        assertEquals("final", open().load(KEY).data().goal());
        assertFalse(fileNames().contains(KEY + ".json.tmp"));
        assertTrue(store.completedWrites() < threads * savesPerThread, "saves were coalesced");
    }

    @Test
    void loadWritesPendingSaveFirst() {
        WorldStore store = open(Duration.ofHours(1));
        store.load(KEY);
        store.requestSave(KEY, TestData.withGoal("pending"));

        LoadResult result = store.load(KEY);

        assertEquals("pending", result.data().goal());
    }

    @Test
    void closeFlushesAndLaterSavesStillWrite() throws IOException {
        WorldStore store = open(Duration.ofHours(1));
        store.load(KEY);
        store.requestSave(KEY, TestData.withGoal("on close"));
        store.close();
        assertTrue(Files.readString(main()).contains("on close"));

        store.requestSave(KEY, TestData.withGoal("after close"));

        assertTrue(Files.readString(main()).contains("after close"));
    }

    @Test
    void separateWorldsUseSeparateFiles() throws IOException {
        WorldStore store = open();
        String server = WorldKey.multiplayer("play.example.net");
        store.load(KEY);
        store.load(server);
        store.requestSave(KEY, TestData.withGoal("single"));
        store.requestSave(server, TestData.withGoal("multi"));
        store.flush();

        assertEquals(List.of("mp-play.example.net.json", KEY + ".json"), fileNames());
        assertEquals("multi", open().load(server).data().goal());
    }
}
