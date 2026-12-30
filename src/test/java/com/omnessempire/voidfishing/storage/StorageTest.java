package com.omnessempire.voidfishing.storage;

import static org.junit.jupiter.api.Assertions.*;

import com.omnessempire.voidfishing.core.Economy;
import com.omnessempire.voidfishing.core.EnchantId;
import com.omnessempire.voidfishing.core.IslandData;
import com.omnessempire.voidfishing.core.PlayerData;
import com.omnessempire.voidfishing.core.Reward;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StorageTest {
    @TempDir Path dir;
    private Path root;
    private final Logger log = Logger.getAnonymousLogger();

    @BeforeEach
    void quiet() {
        root = dir.resolve("data");
        log.setLevel(Level.OFF);
    }

    private DataStore open(String type) throws IOException {
        return new DataStore(root, dir.resolve("backups"), type, log);
    }

    private static PlayerData player(int seed) {
        PlayerData p = new PlayerData(new UUID(42, seed), "Igrač" + seed);
        p.lang = seed % 2 == 0 ? "hr" : "en";
        p.rodToken = UUID.randomUUID();
        p.enchants.put(EnchantId.CIRCUIT_HOOK.id, 2);
        p.particles = "reduced";
        p.sounds = false;
        p.claimedTasks.add("catches");
        p.stats.put("catches", 900L + seed);
        Economy.grant(p, new Reward(1000 + seed, 10 + seed, Map.of("relic_idol", 1, "copper_gear", 5 + seed)));
        return p;
    }

    private static IslandData island(String id, PlayerData... members) {
        IslandData i = new IslandData();
        i.id = id;
        i.owner = members[0].uuid;
        for (PlayerData m : members) i.members.put(m.uuid, m.name);
        i.world = "world";
        i.region = IslandData.Box.of(-50, -64, -50, 50, 320, 50);
        i.fishingArea = IslandData.Box.of(-24, 30, -24, 24, 63, 24);
        i.dock = new double[] {0.5, 64, 0.5};
        i.winchTier = 1;
        i.winchParts.addAll(List.of("frame", "reel", "motor"));
        i.treasuryMicros = 123_456_789;
        return i;
    }

    private static String json(Object o) {
        return Json.GSON.toJson(o);
    }

    @Test
    void bothBackendsKeepEverythingAcrossARestart() throws Exception {
        for (String type : List.of("json", "sqlite")) {
            root = dir.resolve(type);
            PlayerData a = player(1);
            PlayerData b = player(2);
            IslandData island = island("test", a, b);
            DataStore store = open(type);
            assertNull(store.loadPlayer(a.uuid).join());
            store.commit(List.of(a, b), List.of(island)).join();
            a.crowns += 5;
            store.commit(List.of(a), List.of());
            store.close();
            store = open(type);
            assertEquals(type, store.type());
            assertEquals(json(a), json(store.loadPlayer(a.uuid).join()));
            assertEquals(json(b), json(store.loadPlayer(b.uuid).join()));
            assertEquals(json(island), json(store.loadIslands().getFirst()));
            assertTrue(store.loadIslands().getFirst().isMember(b.uuid));
            store.deleteIsland("test").join();
            assertTrue(store.loadIslands().isEmpty());
            store.close();
        }
    }

    @Test
    void aBurstOfSavesEndsWithTheNewestState() throws Exception {
        PlayerData p = player(1);
        DataStore store = open("json");
        for (int i = 0; i < 300; i++) {
            p.crowns = i;
            store.commit(List.of(p), List.of());
        }
        assertEquals(299, store.loadPlayer(p.uuid).join().crowns);
        store.close();
        store = open("json");
        assertEquals(299, store.loadPlayer(p.uuid).join().crowns);
        store.close();
        try (Stream<Path> files = Files.walk(root)) {
            assertTrue(files.noneMatch(f -> f.toString().endsWith(".tmp")));
        }
    }

    @Test
    void anInterruptedTransactionIsCompletedOnTheNextStart() throws Exception {
        PlayerData p = player(1);
        IslandData island = island("test", p);
        JsonStorage storage = new JsonStorage(root);
        storage.write(List.of(Json.write(p), Json.write(island)));
        // The motor leaves the player and enters the island, but only the player file is written before the "crash".
        p.crowns -= 500;
        island.winchTier = 2;
        List<Doc> docs = List.of(Json.write(p), Json.write(island));
        JsonStorage.replace(root.resolve("journal.json"), Json.GSON.toJson(Map.of("docs", docs)));
        JsonStorage.replace(root.resolve("players/" + p.uuid + ".json"), docs.get(0).json());

        DataStore store = open("json");
        assertEquals(p.crowns, store.loadPlayer(p.uuid).join().crowns);
        assertEquals(2, store.loadIslands().getFirst().winchTier);
        assertFalse(Files.exists(root.resolve("journal.json")));
        store.close();
    }

    @Test
    void aJournalNeverOverwritesNewerData() throws Exception {
        PlayerData p = player(1);
        IslandData island = island("test", p);
        List<Doc> old = List.of(Json.write(p), Json.write(island));
        p.crowns = 77;
        new JsonStorage(root).write(List.of(Json.write(p)));
        JsonStorage.replace(root.resolve("journal.json"), Json.GSON.toJson(Map.of("docs", old)));
        assertEquals(77, Json.player(p.uuid.toString(), new JsonStorage(root).load(new Doc.Key(Doc.Kind.PLAYER, p.uuid.toString())).json()).crowns);
    }

    @Test
    void sqliteWritesAllDocumentsOrNone() throws Exception {
        Files.createDirectories(root);
        PlayerData p = player(1);
        try (SqliteStorage db = new SqliteStorage(root.resolve("data.db"))) {
            Doc good = Json.write(p);
            Doc bad = new Doc(Doc.Kind.ISLAND, "broken", 1, null);
            assertThrows(IOException.class, () -> db.write(List.of(good, bad)));
            assertNull(db.load(good.key()));
        }
    }

    @Test
    void damagedDataIsKeptAndNeverBecomesAnEmptyWallet() throws Exception {
        PlayerData p = player(1);
        IslandData ok = island("ok", p);
        IslandData broken = island("broken", p);
        DataStore store = open("json");
        store.commit(List.of(p), List.of(ok, broken)).join();
        store.close();
        Path file = root.resolve("players/" + p.uuid + ".json");
        for (String damage : List.of("{\"format\":1,\"crowns\":", "", "{}", "{\"format\":99}", Files.readString(file).replace("\"crowns\": 1001", "\"crowns\": -1"))) {
            Files.writeString(file, damage);
            Files.writeString(root.resolve("islands/broken.json"), damage);
            DataStore again = open("json");
            assertInstanceOf(CorruptDataException.class, assertThrows(CompletionException.class, () -> again.loadPlayer(p.uuid).join()).getCause());
            assertEquals(List.of("ok"), again.loadIslands().stream().map(i -> i.id).toList());
            assertTrue(again.islandExists("broken").join(), "the name stays taken");
            again.close();
            assertEquals(damage, Files.readString(file));
        }
        try (Stream<Path> copies = Files.list(root.resolve("corrupt"))) {
            assertTrue(copies.count() >= 5);
        }
    }

    @Test
    void migrationMovesAndVerifiesEverythingAndTheBackupRestores() throws Exception {
        List<PlayerData> players = new ArrayList<>();
        for (int i = 0; i < 40; i++) players.add(player(i));
        List<IslandData> islands = new ArrayList<>();
        for (int i = 0; i < 10; i++) islands.add(island("island-" + i, players.get(i), players.get(i + 10)));
        DataStore store = open("json");
        store.commit(players, islands).join();
        DataStore.Migration m = store.migrateToSqlite().join();
        assertEquals(40, m.players());
        assertEquals(10, m.islands());
        assertEquals(players.stream().mapToLong(p -> p.crowns).sum(), m.crowns());
        assertEquals(players.stream().mapToLong(p -> p.shards).sum(), m.shards());
        assertEquals("sqlite", store.type());
        players.getFirst().crowns = 5;
        store.commit(List.of(players.getFirst()), List.of()).join();
        assertThrows(CompletionException.class, () -> store.migrateToSqlite().join());
        store.close();

        // Even with the config still on json, the data must not disappear.
        DataStore again = open("json");
        assertEquals("sqlite", again.type());
        assertEquals(5, again.loadPlayer(players.getFirst().uuid).join().crowns);
        assertEquals(10, again.loadIslands().size());
        Path sqliteBackup = again.backup().join();
        again.close();
        assertTrue(Files.size(sqliteBackup.resolve("data.db")) > 0);

        // Documented rollback: an empty data folder plus the content of the backup.
        root = dir.resolve("restored");
        copy(m.backup(), root);
        DataStore restored = open("json");
        assertEquals("json", restored.type());
        assertEquals(1000, restored.loadPlayer(players.getFirst().uuid).join().crowns);
        assertEquals(10, restored.loadIslands().size());
        restored.close();
        root = dir.resolve("restored-sqlite");
        copy(sqliteBackup, root);
        DataStore fromSqlite = open("sqlite");
        assertEquals(5, fromSqlite.loadPlayer(players.getFirst().uuid).join().crowns);
        fromSqlite.close();
    }

    private static void copy(Path from, Path to) throws IOException {
        try (Stream<Path> files = Files.walk(from)) {
            for (Path f : files.toList()) {
                Path target = to.resolve(from.relativize(f).toString());
                if (Files.isDirectory(f)) Files.createDirectories(target);
                else Files.copy(f, target);
            }
        }
    }

    @Test
    void switchingTheConfigOnAnExistingJsonServerKeepsJson() throws Exception {
        PlayerData p = player(1);
        DataStore store = open("json");
        store.commit(List.of(p), List.of()).join();
        store.close();
        store = open("sqlite");
        assertEquals("json", store.type());
        assertEquals(p.crowns, store.loadPlayer(p.uuid).join().crowns);
        store.close();
    }

    @Test
    void aFreshServerMayStartOnSqliteAndUnknownTypesAreRefused() throws Exception {
        DataStore store = open("json");
        store.close();
        store = open("sqlite");
        assertEquals("sqlite", store.type());
        store.close();
        assertThrows(IOException.class, () -> open("mysql"));
    }

    @Test
    void migrationStopsWhenAFileIsDamaged() throws Exception {
        PlayerData p = player(1);
        DataStore store = open("json");
        store.commit(List.of(p, player(2)), List.of()).join();
        Files.writeString(root.resolve("players/" + p.uuid + ".json"), "{");
        assertThrows(CompletionException.class, () -> store.migrateToSqlite().join());
        assertEquals("json", store.type());
        assertFalse(Files.exists(root.resolve("data.db")));
        store.close();
    }
}
