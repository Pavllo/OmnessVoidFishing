package com.omnessempire.voidfishing.storage;

/** Immutable snapshot of one player or island, ready to be written off the main thread. */
public record Doc(Kind kind, String id, long revision, String json) {
    public enum Kind {
        PLAYER("players"), ISLAND("islands");

        public final String folder;

        Kind(String folder) {
            this.folder = folder;
        }
    }

    public Key key() {
        return new Key(kind, id);
    }

    public record Key(Kind kind, String id) {}
}
