package com.omnessempire.voidfishing.storage;

import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

/**
 * One file per player and island. Several documents are first written to a journal file; if the server dies
 * half way, the journal is replayed on the next start, so player and island never disagree.
 */
public final class JsonStorage implements Storage {
    private static final class Journal {
        List<Doc> docs;
    }

    private final Path root;
    private final Path journal;

    public JsonStorage(Path root) throws IOException {
        this.root = root;
        this.journal = root.resolve("journal.json");
        for (Doc.Kind kind : Doc.Kind.values()) Files.createDirectories(root.resolve(kind.folder));
        if (Files.exists(journal)) replay();
    }

    private void replay() throws IOException {
        Journal pending;
        try {
            pending = Json.GSON.fromJson(Files.readString(journal), Journal.class);
            if (pending == null || pending.docs == null) throw new JsonParseException("empty journal");
            for (Doc doc : pending.docs) Json.parse(doc.key(), doc.json());
        } catch (RuntimeException e) {
            throw new CorruptDataException("Unreadable journal, copied to " + quarantine(journal), e);
        }
        for (Doc doc : pending.docs) {
            Path file = file(doc.key());
            // A newer file means this journal was already applied and play went on.
            if (Files.exists(file)) {
                try {
                    if (load(doc.key()).revision() >= doc.revision()) continue;
                } catch (CorruptDataException e) {
                    // load() kept a copy; the journal holds the complete newer state.
                }
            }
            replace(file, doc.json());
        }
        Files.delete(journal);
    }

    @Override
    public String type() {
        return "json";
    }

    private Path file(Doc.Key key) {
        return root.resolve(key.kind().folder).resolve(key.id() + ".json");
    }

    @Override
    public Doc load(Doc.Key key) throws IOException {
        Path file = file(key);
        if (!Files.exists(file)) return null;
        try {
            return Json.parse(key, Files.readString(file));
        } catch (RuntimeException | java.nio.charset.CharacterCodingException e) {
            throw new CorruptDataException("Unreadable " + file.getFileName() + ", copied to " + quarantine(file), e);
        }
    }

    private Path quarantine(Path file) throws IOException {
        Path folder = Files.createDirectories(root.resolve("corrupt"));
        String hash = Integer.toHexString(java.util.Arrays.hashCode(Files.readAllBytes(file)));
        Path copy = folder.resolve(file.getFileName() + "." + hash);
        if (!Files.exists(copy)) Files.copy(file, copy);
        return copy;
    }

    @Override
    public List<String> ids(Doc.Kind kind) throws IOException {
        try (Stream<Path> files = Files.list(root.resolve(kind.folder))) {
            return files.map(f -> f.getFileName().toString()).filter(n -> n.endsWith(".json"))
                    .map(n -> n.substring(0, n.length() - 5)).sorted().toList();
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
    }

    @Override
    public void write(Collection<Doc> docs) throws IOException {
        if (docs.size() > 1) {
            Journal pending = new Journal();
            pending.docs = List.copyOf(docs);
            replace(journal, Json.GSON.toJson(pending));
        }
        for (Doc doc : docs) replace(file(doc.key()), doc.json());
        if (docs.size() > 1) Files.delete(journal);
    }

    static void replace(Path file, String content) throws IOException {
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        try (FileChannel out = FileChannel.open(temp, StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
            ByteBuffer bytes = ByteBuffer.wrap(content.getBytes(StandardCharsets.UTF_8));
            while (bytes.hasRemaining()) out.write(bytes);
            out.force(true);
        }
        try {
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    @Override
    public void delete(Doc.Key key) throws IOException {
        Files.deleteIfExists(file(key));
    }

    @Override
    public void backup(Path target) throws IOException {
        for (Doc.Kind kind : Doc.Kind.values()) {
            Path folder = Files.createDirectories(target.resolve(kind.folder));
            for (String id : ids(kind)) Files.copy(file(new Doc.Key(kind, id)), folder.resolve(id + ".json"));
        }
    }

    @Override
    public void close() {}
}
