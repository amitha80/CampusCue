package campuscue.repository;

import campuscue.exceptions.DataAccessException;
import campuscue.util.CSVHandler;
import campuscue.util.FileManager;
import campuscue.util.IDGenerator;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Generic base class for every CSV-backed repository (Template Method).
 * <p>
 * The file is parsed once into an in-memory {@link LinkedHashMap} cache keyed by
 * ID (fast lookup, insertion order kept). Every change rewrites the whole file
 * through {@link FileManager#safeWrite}; if the write fails the cache is
 * reloaded from disk so memory never claims a change the file does not have.
 * All public methods are {@code synchronized}, so the reminder scheduler thread
 * and the Swing thread can use a repository safely.
 * <p>
 * Subclasses only describe how one record maps to and from a CSV row.
 *
 * @param <T> model type stored by this repository
 */
public abstract class CsvRepository<T> {

    private static final Logger LOG = Logger.getLogger(CsvRepository.class.getName());

    private final FileManager fileManager;
    private final Path file;
    private final String[] header;
    private final IDGenerator idGenerator;
    private final Map<String, T> cache = new LinkedHashMap<>();
    private final List<String> loadWarnings = new ArrayList<>();

    protected CsvRepository(FileManager fileManager, String fileName, String[] header, String idPrefix) {
        this.fileManager = fileManager;
        this.file = fileManager.resolve(fileName);
        this.header = header.clone();
        this.idGenerator = new IDGenerator(idPrefix);
    }

    /** ID of a record. */
    protected abstract String idOf(T record);

    /** Converts a CSV row (already checked to have the right column count) into a record. */
    protected abstract T fromRecord(List<String> row);

    /** Converts a record into CSV fields in header order. */
    protected abstract List<String> toRecord(T record);

    // ------------------------------------------------------------------ load

    /**
     * Loads the file into memory. A missing file is created with its header.
     * Malformed rows are skipped and reported in {@link #getLoadWarnings()},
     * and a timestamped backup of the damaged file is kept.
     */
    public synchronized void load() throws DataAccessException {
        cache.clear();
        loadWarnings.clear();
        idGenerator.reset();
        try {
            if (!fileManager.exists(file)) {
                CSVHandler.writeRecords(fileManager, file, header, Collections.<List<String>>emptyList());
                return;
            }
            List<List<String>> rows = CSVHandler.readRecords(fileManager, file);
            int start = 0;
            if (!rows.isEmpty() && !rows.get(0).isEmpty() && rows.get(0).get(0).trim().equalsIgnoreCase(header[0])) {
                start = 1;
            } else if (!rows.isEmpty()) {
                loadWarnings.add(fileName() + ": header row missing; reading all rows as data.");
            }
            for (int i = start; i < rows.size(); i++) {
                List<String> row = rows.get(i);
                int recordNo = i + 1;
                if (row.size() != header.length) {
                    loadWarnings.add(fileName() + " record " + recordNo + ": expected " + header.length
                            + " fields but found " + row.size() + " – skipped.");
                    continue;
                }
                try {
                    T record = fromRecord(row);
                    String id = idOf(record);
                    if (cache.containsKey(id)) {
                        loadWarnings.add(fileName() + " record " + recordNo + ": duplicate ID " + id + " – skipped.");
                        continue;
                    }
                    cache.put(id, record);
                    idGenerator.observe(id);
                } catch (RuntimeException e) {
                    loadWarnings.add(fileName() + " record " + recordNo + ": " + e.getMessage() + " – skipped.");
                }
            }
            if (!loadWarnings.isEmpty()) {
                Path backup = fileManager.backupFile(file, "malformed");
                loadWarnings.add(fileName() + ": original file backed up to " + backup.getFileName());
            }
        } catch (IOException e) {
            throw new DataAccessException("Could not read " + fileName() + ": " + e.getMessage(), e);
        }
    }

    public synchronized List<String> getLoadWarnings() {
        return new ArrayList<>(loadWarnings);
    }

    // ----------------------------------------------------------------- query

    public synchronized List<T> findAll() {
        return new ArrayList<>(cache.values());
    }

    public synchronized Optional<T> findById(String id) {
        return Optional.ofNullable(id == null ? null : cache.get(id));
    }

    public synchronized boolean exists(String id) {
        return id != null && cache.containsKey(id);
    }

    public synchronized List<T> findWhere(Predicate<T> filter) {
        return cache.values().stream().filter(filter).collect(Collectors.toList());
    }

    public synchronized int count() {
        return cache.size();
    }

    // ---------------------------------------------------------------- change

    public synchronized String nextId() {
        return idGenerator.next();
    }

    /** Inserts or updates one record and persists the file. */
    public synchronized T save(T record) throws DataAccessException {
        cache.put(idOf(record), record);
        idGenerator.observe(idOf(record));
        persist();
        return record;
    }

    /** Inserts or updates many records with a single file write. */
    public synchronized void saveAll(Collection<T> records) throws DataAccessException {
        if (records.isEmpty()) {
            return;
        }
        for (T r : records) {
            cache.put(idOf(r), r);
            idGenerator.observe(idOf(r));
        }
        persist();
    }

    public synchronized boolean delete(String id) throws DataAccessException {
        if (cache.remove(id) == null) {
            return false;
        }
        persist();
        return true;
    }

    private void persist() throws DataAccessException {
        List<List<String>> rows = new ArrayList<>(cache.size());
        for (T record : cache.values()) {
            rows.add(toRecord(record));
        }
        try {
            CSVHandler.writeRecords(fileManager, file, header, rows);
        } catch (IOException e) {
            // keep memory consistent with what is really on disk
            try {
                load();
            } catch (DataAccessException reloadFailure) {
                LOG.log(Level.SEVERE, "Reload after failed write also failed", reloadFailure);
            }
            throw new DataAccessException("Could not save " + fileName() + ": " + e.getMessage(), e);
        }
    }

    protected String fileName() {
        return file.getFileName().toString();
    }

    public Path getFile() {
        return file;
    }

    // ------------------------------------------------------- field helpers

    protected static String str(String s) {
        return s == null ? "" : s;
    }

    protected static boolean bool(String s) {
        String t = s.trim();
        if (t.equalsIgnoreCase("true")) {
            return true;
        }
        if (t.equalsIgnoreCase("false")) {
            return false;
        }
        throw new IllegalArgumentException("invalid boolean '" + s + "'");
    }

    protected static String required(String s, String field) {
        if (s == null || s.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " is empty");
        }
        return s.trim();
    }
}
