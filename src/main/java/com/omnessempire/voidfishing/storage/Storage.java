package com.omnessempire.voidfishing.storage;

import java.io.IOException;
import java.util.Collection;
import java.util.List;

/** A blocking backend. {@link DataStore} is its only caller and uses a single thread. */
public interface Storage extends AutoCloseable {
    String type();

    /** @return the document, or null if it does not exist */
    Doc load(Doc.Key key) throws IOException;

    List<String> ids(Doc.Kind kind) throws IOException;

    /** Writes all documents or none of them, including across a crash. */
    void write(Collection<Doc> docs) throws IOException;

    void delete(Doc.Key key) throws IOException;

    /** Writes a restorable copy into an existing empty directory. */
    void backup(java.nio.file.Path target) throws IOException;

    @Override
    void close() throws IOException;
}
