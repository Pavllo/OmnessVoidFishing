package com.omnessempire.voidfishing.storage;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** A single local database file, using the SQLite driver that ships inside Paper. */
public final class SqliteStorage implements Storage {
    private final Connection db;

    public SqliteStorage(Path file) throws IOException {
        try {
            Class.forName("org.sqlite.JDBC");
            db = DriverManager.getConnection("jdbc:sqlite:" + file);
            try (Statement s = db.createStatement()) {
                s.execute("PRAGMA journal_mode=WAL");
                s.execute("PRAGMA synchronous=FULL");
                for (Doc.Kind kind : Doc.Kind.values()) {
                    s.execute("CREATE TABLE IF NOT EXISTS " + kind.folder + " (id TEXT PRIMARY KEY, revision INTEGER NOT NULL, json TEXT NOT NULL)");
                }
            }
        } catch (SQLException e) {
            throw new IOException("Cannot open " + file, e);
        } catch (ClassNotFoundException e) {
            throw new IOException("This server does not include the SQLite driver", e);
        }
    }

    @Override
    public String type() {
        return "sqlite";
    }

    @Override
    public Doc load(Doc.Key key) throws IOException {
        try (PreparedStatement s = db.prepareStatement("SELECT json FROM " + key.kind().folder + " WHERE id = ?")) {
            s.setString(1, key.id());
            try (ResultSet row = s.executeQuery()) {
                return row.next() ? Json.parse(key, row.getString(1)) : null;
            }
        } catch (SQLException e) {
            throw new IOException(e);
        } catch (RuntimeException e) {
            throw new CorruptDataException("Unreadable row " + key.id() + " in " + key.kind().folder + "; it was left untouched", e);
        }
    }

    @Override
    public List<String> ids(Doc.Kind kind) throws IOException {
        try (Statement s = db.createStatement(); ResultSet row = s.executeQuery("SELECT id FROM " + kind.folder + " ORDER BY id")) {
            List<String> ids = new ArrayList<>();
            while (row.next()) ids.add(row.getString(1));
            return ids;
        } catch (SQLException e) {
            throw new IOException(e);
        }
    }

    @Override
    public void write(Collection<Doc> docs) throws IOException {
        try {
            db.setAutoCommit(false);
            try {
                for (Doc doc : docs) {
                    try (PreparedStatement s = db.prepareStatement("INSERT INTO " + doc.kind().folder
                            + " (id, revision, json) VALUES (?, ?, ?) ON CONFLICT(id) DO UPDATE SET revision = excluded.revision,"
                            + " json = excluded.json WHERE excluded.revision >= revision")) {
                        s.setString(1, doc.id());
                        s.setLong(2, doc.revision());
                        s.setString(3, doc.json());
                        s.executeUpdate();
                    }
                }
                db.commit();
            } catch (SQLException e) {
                db.rollback();
                throw e;
            } finally {
                db.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new IOException(e);
        }
    }

    @Override
    public void delete(Doc.Key key) throws IOException {
        try (PreparedStatement s = db.prepareStatement("DELETE FROM " + key.kind().folder + " WHERE id = ?")) {
            s.setString(1, key.id());
            s.executeUpdate();
        } catch (SQLException e) {
            throw new IOException(e);
        }
    }

    @Override
    public void backup(Path target) throws IOException {
        try (PreparedStatement s = db.prepareStatement("VACUUM INTO ?")) {
            s.setString(1, target.resolve("data.db").toString());
            s.execute();
        } catch (SQLException e) {
            throw new IOException(e);
        }
    }

    @Override
    public void close() throws IOException {
        try {
            db.close();
        } catch (SQLException e) {
            throw new IOException(e);
        }
    }
}
