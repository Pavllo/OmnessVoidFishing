package com.omnessempire.voidfishing.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.omnessempire.voidfishing.core.IslandData;
import com.omnessempire.voidfishing.core.PlayerData;

/** Data format. Raise FORMAT and add an upgrade step in the read methods when a field changes meaning. */
public final class Json {
    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private Json() {}

    public static Doc write(PlayerData player) {
        synchronized (player) {
            player.revision++;
            return new Doc(Doc.Kind.PLAYER, player.uuid.toString(), player.revision, GSON.toJson(player));
        }
    }

    public static Doc write(IslandData island) {
        synchronized (island) {
            island.revision++;
            return new Doc(Doc.Kind.ISLAND, island.id, island.revision, GSON.toJson(island));
        }
    }

    /** Parses and checks a document, so damage is noticed on load instead of being saved back. */
    public static Doc parse(Doc.Key key, String json) {
        return switch (key.kind()) {
            case PLAYER -> new Doc(key.kind(), key.id(), player(key.id(), json).revision, json);
            case ISLAND -> new Doc(key.kind(), key.id(), island(key.id(), json).revision, json);
        };
    }

    public static PlayerData player(String id, String json) {
        PlayerData p = read(json, PlayerData.class, PlayerData.FORMAT);
        if (p.uuid == null || !p.uuid.toString().equals(id)) throw new JsonParseException("uuid does not match " + id);
        if (p.crowns < 0 || p.shards < 0) throw new JsonParseException("negative balance");
        if (p.storage == null || p.enchants == null || p.stats == null || p.discovered == null || p.kept == null || p.claimedTasks == null) {
            throw new JsonParseException("a collection is null");
        }
        if (p.storage.values().stream().anyMatch(v -> v == null || v <= 0)) throw new JsonParseException("bad item amount");
        return p;
    }

    public static IslandData island(String id, String json) {
        IslandData i = read(json, IslandData.class, IslandData.FORMAT);
        if (!id.equals(i.id)) throw new JsonParseException("id does not match " + id);
        if (i.owner == null || i.world == null || i.region == null || i.members == null || i.winchParts == null || i.treasuryMicros < 0) {
            throw new JsonParseException("a required field is missing");
        }
        return i;
    }

    private static <T> T read(String json, Class<T> type, int format) {
        JsonObject object = GSON.fromJson(json, JsonObject.class);
        if (object == null || !object.has("format")) throw new JsonParseException("empty or without a format version");
        if (object.get("format").getAsInt() != format) throw new JsonParseException("unsupported format " + object.get("format"));
        return GSON.fromJson(object, type);
    }
}
