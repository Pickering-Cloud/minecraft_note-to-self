package io.github.bpickering2108.remindme.core.storage;

import io.github.bpickering2108.remindme.core.OnceReporter;
import io.github.bpickering2108.remindme.core.Reporter;
import io.github.bpickering2108.remindme.core.model.WorldData;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Loads and saves per-world data files in one directory, one {@code <key>.json} per world.
 *
 * <p>Guarantees:
 * <ul>
 *   <li>No public method throws. Problems are logged once and the store degrades safely.</li>
 *   <li>Saves are debounced: many edits in quick succession produce one write, on a background
 *       thread. {@link #flush()} writes immediately (call it when leaving a world).</li>
 *   <li>Writes are atomic and keep a {@code .bak} of the previous file.</li>
 *   <li>A corrupt file is moved aside (never deleted) and the backup is tried.</li>
 *   <li>A file written by a newer version, or one that cannot be read, is never overwritten.
 *       Saving is only allowed for keys that {@link #load} reported as writable.</li>
 * </ul>
 */
public final class WorldStore implements AutoCloseable {

    /** Delay between the last edit and the write. */
    public static final Duration DEFAULT_DEBOUNCE = Duration.ofMillis(500);

    static final String FILE_SUFFIX = ".json";
    static final String CORRUPT_SUFFIX = ".corrupt-";
    static final String PRE_MIGRATION_SUFFIX = ".v";

    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneOffset.UTC);

    private final Path directory;
    private final OnceReporter reporter;
    private final WorldDataCodec codec;
    private final long debounceMillis;
    private final Clock clock;

    private final Set<String> writable = ConcurrentHashMap.newKeySet();
    private final Map<String, WorldData> pending = new ConcurrentHashMap<>();
    private final AtomicBoolean drainScheduled = new AtomicBoolean();
    private final AtomicInteger completedWrites = new AtomicInteger();
    private final Object writeLock = new Object();
    private final ScheduledExecutorService executor;
    private volatile boolean closed;

    /**
     * @param directory where the files live, for example {@code <game dir>/notetoself/worlds}
     * @param reporter  where problems are logged
     */
    public WorldStore(Path directory, Reporter reporter) {
        this(directory, reporter, DEFAULT_DEBOUNCE, new WorldDataCodec(), Clock.systemUTC());
    }

    WorldStore(Path directory, Reporter reporter, Duration debounce, WorldDataCodec codec, Clock clock) {
        this.directory = directory;
        this.reporter = new OnceReporter(reporter);
        this.debounceMillis = Math.max(0, debounce.toMillis());
        this.codec = codec;
        this.clock = clock;
        this.executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "RemindMe-Save");
            thread.setDaemon(true);
            return thread;
        });
    }

    /** The data file for a world key. */
    public Path fileFor(String key) {
        return directory.resolve(key + FILE_SUFFIX);
    }

    /**
     * Loads a world's data, recovering from damage where possible. Any pending save is written
     * first, so leaving and quickly rejoining a world never loads stale data.
     */
    public LoadResult load(String key) {
        flush();
        writable.remove(key);
        try {
            LoadResult result = loadFile(key);
            if (result.writable()) {
                writable.add(key);
            }
            return result;
        } catch (IOException | RuntimeException e) {
            reporter.warnOnce("load:" + key + ":" + e.getClass().getName(),
                    "Could not load Note to Self data for " + key + "; it will not be changed this session", e);
            return new LoadResult(WorldData.empty(), LoadResult.Status.UNREADABLE, false);
        }
    }

    /**
     * Schedules a save. Only the latest data per key is written. Ignored (with one log line) if
     * the key was not loaded as writable.
     */
    public void requestSave(String key, WorldData data) {
        if (key == null || data == null) {
            return;
        }
        if (!writable.contains(key)) {
            reporter.warnOnce("readonly:" + key,
                    "Not saving Note to Self data for " + key + " because its file could not be safely loaded", null);
            return;
        }
        pending.put(key, data);
        if (closed) {
            flush();
            return;
        }
        if (drainScheduled.compareAndSet(false, true)) {
            try {
                executor.schedule(this::flush, debounceMillis, TimeUnit.MILLISECONDS);
            } catch (RejectedExecutionException e) {
                drainScheduled.set(false);
                flush();
            }
        }
    }

    /** Writes every pending save now, on the calling thread. */
    public void flush() {
        try {
            synchronized (writeLock) {
                drainScheduled.set(false);
                for (String key : pending.keySet()) {
                    WorldData data = pending.remove(key);
                    if (data != null) {
                        write(key, data);
                    }
                }
            }
        } catch (RuntimeException e) {
            reporter.warnOnce("flush:" + e.getClass().getName(), "Unexpected error while saving Note to Self data", e);
        }
    }

    /** Writes pending saves and stops the background thread. Later saves are written immediately. */
    @Override
    public void close() {
        closed = true;
        flush();
        executor.shutdown();
    }

    /** Number of files written so far. For tests. */
    int completedWrites() {
        return completedWrites.get();
    }

    private void write(String key, WorldData data) {
        try {
            AtomicFiles.write(fileFor(key), codec.encode(data));
            completedWrites.incrementAndGet();
        } catch (IOException | RuntimeException e) {
            // Keep the data so the next flush (or close) tries again, unless newer data arrived.
            pending.putIfAbsent(key, data);
            reporter.warnOnce("save:" + key + ":" + e.getClass().getName(),
                    "Could not save Note to Self data for " + key + "; will retry on the next save", e);
        }
    }

    private LoadResult loadFile(String key) throws IOException {
        Path main = fileFor(key);
        if (!Files.exists(main)) {
            return new LoadResult(WorldData.empty(), LoadResult.Status.NEW, true);
        }
        String text;
        try {
            text = AtomicFiles.read(main);
        } catch (IOException e) {
            reporter.warnOnce("read:" + key, "Could not read " + main + "; it will not be changed this session", e);
            return new LoadResult(WorldData.empty(), LoadResult.Status.UNREADABLE, false);
        }
        WorldDataCodec.Decoded decoded = codec.decode(text);
        return switch (decoded.status()) {
            case OK -> new LoadResult(decoded.data(), LoadResult.Status.LOADED, true);
            case MIGRATED -> migrated(main, decoded);
            case FUTURE_VERSION -> futureVersion(main, decoded);
            case CORRUPT -> recoverFromBackup(key, main, decoded);
        };
    }

    private LoadResult migrated(Path main, WorldDataCodec.Decoded decoded) throws IOException {
        AtomicFiles.copyOnce(main, PRE_MIGRATION_SUFFIX + decoded.fileVersion());
        reporter.info("Upgraded " + main.getFileName() + " from schema version " + decoded.fileVersion()
                + "; the original was kept as " + main.getFileName() + PRE_MIGRATION_SUFFIX + decoded.fileVersion());
        return new LoadResult(decoded.data(), LoadResult.Status.MIGRATED, true);
    }

    private LoadResult futureVersion(Path file, WorldDataCodec.Decoded decoded) {
        reporter.warnOnce("future:" + file, file + " was written by a newer version of Note to Self (schema version "
                + decoded.fileVersion() + "); it will not be shown or changed", null);
        return new LoadResult(WorldData.empty(), LoadResult.Status.FUTURE_VERSION, false);
    }

    private LoadResult recoverFromBackup(String key, Path main, WorldDataCodec.Decoded broken) throws IOException {
        Path aside = moveAsideCorrupt(main, broken.error());
        Path backup = AtomicFiles.sibling(main, AtomicFiles.BACKUP_SUFFIX);
        if (!Files.exists(backup)) {
            reporter.info("Starting a fresh Note to Self notebook for " + key + "; the damaged file is kept as "
                    + aside.getFileName());
            return new LoadResult(WorldData.empty(), LoadResult.Status.RECOVERED_FRESH, true);
        }
        WorldDataCodec.Decoded fromBackup = codec.decode(AtomicFiles.read(backup));
        if (fromBackup.usable()) {
            reporter.info("Recovered Note to Self data for " + key + " from " + backup.getFileName());
            return new LoadResult(fromBackup.data(), LoadResult.Status.RECOVERED_FROM_BACKUP, true);
        }
        if (fromBackup.status() == WorldDataCodec.Status.FUTURE_VERSION) {
            return futureVersion(backup, fromBackup);
        }
        moveAsideCorrupt(backup, fromBackup.error());
        reporter.info("Starting a fresh Note to Self notebook for " + key + "; the damaged files were kept");
        return new LoadResult(WorldData.empty(), LoadResult.Status.RECOVERED_FRESH, true);
    }

    private Path moveAsideCorrupt(Path file, Exception cause) throws IOException {
        Path aside = AtomicFiles.moveAside(file, CORRUPT_SUFFIX + STAMP.format(clock.instant()));
        reporter.warnOnce("corrupt:" + aside, file.getFileName() + " could not be read and was moved to "
                + aside.getFileName(), cause);
        return aside;
    }
}
