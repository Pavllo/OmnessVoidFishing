package com.omnessempire.voidfishing.storage;

import java.io.IOException;

/** The stored document is unreadable. It has been copied aside and must not be overwritten. */
public final class CorruptDataException extends IOException {
    public CorruptDataException(String message, Throwable cause) {
        super(message, cause);
    }
}
