package com.omnessempire.voidfishing.storage;

import com.omnessempire.voidfishing.core.IslandData;
import com.omnessempire.voidfishing.core.PlayerData;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Orders all I/O on one thread. Snapshots are taken by the caller at commit time and queued, so for each owner a
 * newer state is always written after an older one. A batch that fails is kept and retried with the next one.
 */
public final class DataStore {
    private static final String ACTIVE = "active-backend";
    private static final String DATABASE = "data.db";

    public record Migration(int players, int islands, long crowns, long shards, Path backup) {}

    private final Path root;
    private final Path backups;
    private final Logger log;
    private final ExecutorService io = Executors.newSingleThreadExecutor(r -> new Thread(r, "OmnessVoidFishing-IO"));
    /** Documents not on disk yet. Only touched by the I/O thread. */
    private final Map<Doc.Key, Doc> unwritten = new LinkedHashMap<>();
    private Storage storage;

    /**
     * Opens the backend that holds the data. A changed storage.type alone never switches an existing server:
     * the marker file wins until a migration moves the data.
     */
    public DataStore(Path root, Path backups, String configured, Logger log) throws IOException {
        this.root = root;
        this.backups = backups;
        this.log = log;
        if (!configured.equals("json") && !configured.equals("sqlite")) throw new IOException("storage.type must be json or sqlite, not " + configured);
        Files.createDirectories(root);
        Path marker = root.resolve(ACTIVE);
        String active = Files.exists(marker) ? Files.readString(marker).strip() : detect();
        if (active == null) active = configured;
        storage = open(active);
        if (!active.equals(configured) && storage.ids(Doc.Kind.PLAYER).isEmpty() && storage.ids(Doc.Kind.ISLAND).isEmpty()
                && !Files.exists(root.resolve("corrupt"))) {
            storage.close();
            storage = open(configured);
            active = configured;
        }
        if (!active.equals(configured)) {
            log.warning("storage.type is " + configured + ", but the player data is in " + active + ". Staying on " + active
                    + (configured.equals("sqlite") ? "; run /vf admin migrate sqlite to move it." : "; see docs/admin-guide.md to go back to a backup."));
        }
        JsonStorage.replace(marker, active);
    }

    /** Finds data when the marker is missing, for example after a manual restore. */
    private String detect() throws IOException {
        if (Files.exists(root.resolve(DATABASE))) return "sqlite";
        try (Storage json = new JsonStorage(root)) {
            return json.ids(Doc.Kind.PLAYER).isEmpty() && json.ids(Doc.Kind.ISLAND).isEmpty() ? null : "json";
        }
    }

    private Storage open(String type) throws IOException {
        return switch (type) {
            case "json" -> new JsonStorage(root);
            case "sqlite" -> new SqliteStorage(root.resolve(DATABASE));
            default -> throw new IOException("Unknown backend in " + ACTIVE + ": " + type);
        };
    }

    public String type() {
        return submit(() -> storage.type()).join();
    }

    private <T> CompletableFuture<T> submit(Callable<T> task) {
        CompletableFuture<T> result = new CompletableFuture<>();
        io.execute(() -> {
            try {
                result.complete(task.call());
            } catch (Throwable t) {
                result.completeExceptionally(t);
            }
        });
        return result;
    }

    /** Loads a player, or completes with null for a new one. */
    public CompletableFuture<PlayerData> loadPlayer(UUID id) {
        return submit(() -> {
            Doc.Key key = new Doc.Key(Doc.Kind.PLAYER, id.toString());
            Doc doc = unwritten.containsKey(key) ? unwritten.get(key) : storage.load(key);
            return doc == null ? null : Json.player(doc.id(), doc.json());
        });
    }

    /** Loads every readable island. Damaged ones are reported and stay untouched on disk. */
    public List<IslandData> loadIslands() {
        return submit(() -> {
            List<IslandData> result = new ArrayList<>();
            for (String id : storage.ids(Doc.Kind.ISLAND)) {
                try {
                    result.add(Json.island(id, storage.load(new Doc.Key(Doc.Kind.ISLAND, id)).json()));
                } catch (CorruptDataException e) {
                    log.log(Level.SEVERE, "Island " + id + " was not loaded: " + e.getMessage(), e);
                }
            }
            return result;
        }).join();
    }

    public CompletableFuture<Boolean> islandExists(String id) {
        return submit(() -> storage.ids(Doc.Kind.ISLAND).contains(id));
    }

    /** Saves the current state of all given objects as one atomic change. Call it right after changing them. */
    public CompletableFuture<Void> commit(Collection<PlayerData> players, Collection<IslandData> islands) {
        List<Doc> docs = new ArrayList<>();
        players.forEach(p -> docs.add(Json.write(p)));
        islands.forEach(i -> docs.add(Json.write(i)));
        if (docs.isEmpty()) return CompletableFuture.completedFuture(null);
        CompletableFuture<Void> result = submit(() -> {
            for (Doc doc : docs) unwritten.merge(doc.key(), doc, (a, b) -> a.revision() > b.revision() ? a : b);
            writeAll();
            return null;
        });
        result.exceptionally(e -> {
            log.log(Level.SEVERE, "Saving failed; the change is kept in memory and retried with the next save", e);
            return null;
        });
        return result;
    }

    private void writeAll() throws IOException {
        if (unwritten.isEmpty()) return;
        storage.write(List.copyOf(unwritten.values()));
        unwritten.clear();
    }

    public CompletableFuture<Void> deleteIsland(String id) {
        return submit(() -> {
            Doc.Key key = new Doc.Key(Doc.Kind.ISLAND, id);
            writeAll();
            storage.delete(key);
            return null;
        });
    }

    public CompletableFuture<Path> backup() {
        return submit(this::backupNow);
    }

    private Path backupNow() throws IOException {
        writeAll();
        String name = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")) + "-" + storage.type();
        Path target = backups.resolve(name);
        for (int i = 2; Files.exists(target); i++) target = backups.resolve(name + "-" + i);
        Files.createDirectories(target);
        storage.backup(target);
        return target;
    }

    /**
     * Copies everything to SQLite, verifies the copy and only then switches. Changes committed meanwhile wait in the
     * queue and land in the new backend. On any failure JSON stays active.
     */
    public CompletableFuture<Migration> migrateToSqlite() {
        return submit(() -> {
            if (storage.type().equals("sqlite")) throw new IOException("SQLite is already active");
            Path database = root.resolve(DATABASE);
            if (Files.exists(database)) throw new IOException(DATABASE + " already exists; move it away first");
            Path backup = backupNow();
            Path temp = root.resolve(DATABASE + ".migrating");
            for (String suffix : List.of("", "-wal", "-shm")) Files.deleteIfExists(root.resolve(temp.getFileName() + suffix));

            List<Doc> source = new ArrayList<>();
            for (Doc.Kind kind : Doc.Kind.values()) {
                for (String id : storage.ids(kind)) source.add(storage.load(new Doc.Key(kind, id)));
            }
            Migration summary;
            try (SqliteStorage copy = new SqliteStorage(temp)) {
                copy.write(source);
                summary = verify(source, copy, backup);
            }
            Files.move(temp, database, StandardCopyOption.ATOMIC_MOVE);
            Storage next = new SqliteStorage(database);
            JsonStorage.replace(root.resolve(ACTIVE), "sqlite");
            storage.close();
            storage = next;
            return summary;
        });
    }

    private static Migration verify(List<Doc> source, Storage copy, Path backup) throws IOException {
        int players = 0;
        int islands = 0;
        long crowns = 0;
        long shards = 0;
        for (Doc original : source) {
            Doc copied = copy.load(original.key());
            if (copied == null) throw new IOException("Missing after copy: " + original.id());
            if (original.kind() == Doc.Kind.PLAYER) {
                PlayerData a = Json.player(original.id(), original.json());
                PlayerData b = Json.player(copied.id(), copied.json());
                if (a.crowns != b.crowns || a.shards != b.shards) throw new IOException("Different balance: " + original.id());
                players++;
                crowns += b.crowns;
                shards += b.shards;
            } else {
                IslandData a = Json.island(original.id(), original.json());
                IslandData b = Json.island(copied.id(), copied.json());
                if (!a.owner.equals(b.owner) || !a.members.equals(b.members)) throw new IOException("Different ownership: " + original.id());
                islands++;
            }
            if (!original.json().equals(copied.json())) throw new IOException("Different content: " + original.id());
        }
        if (copy.ids(Doc.Kind.PLAYER).size() != players || copy.ids(Doc.Kind.ISLAND).size() != islands) {
            throw new IOException("Different number of records");
        }
        return new Migration(players, islands, crowns, shards, backup);
    }

    /** Waits for every queued write. Call after the final commit. */
    public void close() {
        CompletableFuture<Void> last = submit(() -> {
            writeAll();
            storage.close();
            return null;
        });
        io.shutdown();
        try {
            last.join();
            io.awaitTermination(30, TimeUnit.SECONDS);
        } catch (CompletionException e) {
            log.log(Level.SEVERE, "The last save failed. Affected: " + unwritten.keySet(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
