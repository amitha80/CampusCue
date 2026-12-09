package campuscue.util;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.AccessDeniedException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Central place for every file-system operation: resolving the data directory,
 * creating folders, safe (temp file + replace) writes and backups.
 * <p>
 * Only this class and the repositories touch the disk (architecture rule 3.3).
 */
public class FileManager {

    /** System property that overrides the data directory, e.g. {@code -Dcampuscue.data=D:\cc\data}. */
    public static final String DATA_DIR_PROPERTY = "campuscue.data";
    /** Environment variable alternative to {@link #DATA_DIR_PROPERTY}. */
    public static final String DATA_DIR_ENV = "CAMPUSCUE_DATA";

    private static final Logger LOG = Logger.getLogger(FileManager.class.getName());
    private static final DateTimeFormatter BACKUP_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final Path dataDir;
    private final Path backupDir;

    public FileManager(Path dataDir) {
        this.dataDir = dataDir.toAbsolutePath().normalize();
        Path parent = this.dataDir.getParent();
        this.backupDir = (parent != null ? parent : this.dataDir).resolve("backups");
    }

    /**
     * Works out where the data folder lives without depending on the IDE's
     * working directory: system property, then environment variable, then a
     * {@code data} folder next to the application's classes/JAR.
     */
    public static Path resolveDefaultDataDir() {
        String prop = System.getProperty(DATA_DIR_PROPERTY);
        if (prop != null && !prop.trim().isEmpty()) {
            return Paths.get(prop.trim());
        }
        String env = System.getenv(DATA_DIR_ENV);
        if (env != null && !env.trim().isEmpty()) {
            return Paths.get(env.trim());
        }
        try {
            File codeSource = new File(FileManager.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            // classes dir (out/) or the JAR file: the project/app folder is its parent
            File appDir = codeSource.getParentFile();
            if (appDir != null) {
                return appDir.toPath().resolve("data");
            }
        } catch (URISyntaxException | SecurityException | NullPointerException ignored) {
            // fall through to the working directory
        }
        return Paths.get("data");
    }

    public Path getDataDir() {
        return dataDir;
    }

    public Path getBackupDir() {
        return backupDir;
    }

    public Path resolve(String fileName) {
        return dataDir.resolve(fileName);
    }

    public void ensureDirectories() throws IOException {
        Files.createDirectories(dataDir);
        Files.createDirectories(backupDir);
    }

    public boolean exists(Path path) {
        return Files.exists(path);
    }

    public BufferedReader openReader(Path path) throws IOException {
        return Files.newBufferedReader(path, StandardCharsets.UTF_8);
    }

    /**
     * Writes content using the strategy from blueprint section 6.3: write to a
     * temp file in the same folder, flush/close, keep a rolling backup of the
     * old file, then replace the original. If anything fails the original file
     * is left untouched and the exception propagates (no false success).
     */
    public synchronized void safeWrite(Path target, String content) throws IOException {
        Path dir = target.toAbsolutePath().getParent();
        Files.createDirectories(dir);
        Path temp = Files.createTempFile(dir, target.getFileName().toString(), ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                writer.write(content);
                writer.flush();
            }
            if (Files.exists(target) && target.toAbsolutePath().startsWith(dataDir)) {
                rollingBackup(target);
            }
            replaceWithRetry(temp, target);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /** How many times a refused replace is tried before giving up. */
    private static final int REPLACE_ATTEMPTS = 6;

    /**
     * Moves the temp file over the target. On Windows another program (OneDrive,
     * an antivirus scanner, the search indexer) often holds a file open for a
     * moment right after it changes, and the replace is then refused with
     * "access denied". That lock clears within milliseconds, so the move is
     * retried a few times, waiting a little longer each time (under a second in total),
     * before the error is reported.
     */
    private static void replaceWithRetry(Path temp, Path target) throws IOException {
        for (int attempt = 1; ; attempt++) {
            try {
                try {
                    Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
                }
                return;
            } catch (AccessDeniedException e) {
                if (attempt >= REPLACE_ATTEMPTS) {
                    throw e;
                }
                LOG.log(Level.FINE, "Replace of " + target.getFileName() + " refused, retrying", e);
                try {
                    Thread.sleep(50L * attempt);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
            }
        }
    }

    /**
     * Keeps {@code backups/<file>.bak} as the previous version of a data file.
     * Best effort: a failed backup is logged but does not block the save.
     */
    private void rollingBackup(Path target) {
        Path bak = backupDir.resolve(target.getFileName() + ".bak");
        try {
            Files.createDirectories(backupDir);
            if (Files.exists(bak)) {
                bak.toFile().setWritable(true);
            }
            Files.copy(target, bak, StandardCopyOption.REPLACE_EXISTING);
            bak.toFile().setWritable(true);
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Could not back up " + target.getFileName(), e);
        }
    }

    /** Creates a timestamped copy of a file in the backups folder and returns its path. */
    public synchronized Path backupFile(Path source, String tag) throws IOException {
        Files.createDirectories(backupDir);
        String name = source.getFileName() + "." + LocalDateTime.now().format(BACKUP_STAMP)
                + (tag == null || tag.isEmpty() ? "" : "." + tag) + ".bak";
        Path target = backupDir.resolve(name);
        Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
        return target;
    }

    /** Writes an export file (CSV/ICS) chosen by the user anywhere on disk. */
    public void writeTextFile(Path target, String content) throws IOException {
        safeWrite(target, content);
    }
}
