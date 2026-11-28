package io.github.bpickering2108.remindme.core.storage;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

/** File helpers that never leave a half-written data file behind. */
final class AtomicFiles {

    static final String TEMP_SUFFIX = ".tmp";
    static final String BACKUP_SUFFIX = ".bak";

    private AtomicFiles() {
    }

    /**
     * Replaces {@code target} with {@code content}. The text is written to a temporary file and
     * flushed to disk, the current file is copied to {@code .bak}, and the temporary file is
     * then renamed over the target. A crash at any point leaves either the old or the new file.
     */
    static void write(Path target, String content) throws IOException {
        Files.createDirectories(target.toAbsolutePath().getParent());
        Path temp = sibling(target, TEMP_SUFFIX);
        try (FileChannel channel = FileChannel.open(temp,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            ByteBuffer bytes = ByteBuffer.wrap(content.getBytes(StandardCharsets.UTF_8));
            while (bytes.hasRemaining()) {
                channel.write(bytes);
            }
            channel.force(true);
        }
        if (Files.exists(target)) {
            Files.copy(target, sibling(target, BACKUP_SUFFIX), StandardCopyOption.REPLACE_EXISTING);
        }
        try {
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Reads a whole file as UTF-8. */
    static String read(Path file) throws IOException {
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    /**
     * Moves a file aside under a new name ending in {@code suffix}, adding a counter if that
     * name is taken. Returns the new path.
     */
    static Path moveAside(Path file, String suffix) throws IOException {
        Path destination = sibling(file, suffix);
        for (int i = 2; Files.exists(destination); i++) {
            destination = sibling(file, suffix + "-" + i);
        }
        Files.move(file, destination);
        return destination;
    }

    /** Copies a file under a new name ending in {@code suffix}, unless that name already exists. */
    static void copyOnce(Path file, String suffix) throws IOException {
        Path destination = sibling(file, suffix);
        if (!Files.exists(destination)) {
            Files.copy(file, destination);
        }
    }

    static Path sibling(Path file, String suffix) {
        return file.resolveSibling(file.getFileName().toString() + suffix);
    }
}
