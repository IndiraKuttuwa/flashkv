package com.sidhvik.flashkv.core;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Objects;

/**
 * A single key-value entry. A null value marks a tombstone (deleted key).
 * Tombstones flow through the memtable, WAL and SSTables so that a delete
 * in a newer layer can shadow a live value in an older layer.
 */
public record Entry(String key, byte[] value) {
    private static final int PREVIEW_LENGTH = 64;

    public boolean isTombstone() {
        return value == null;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Entry entry
                && Objects.equals(key, entry.key)
                && Arrays.equals(value, entry.value);
    }

    @Override
    public int hashCode() {
        return 31 * Objects.hashCode(key) + Arrays.hashCode(value);
    }

    @Override
    public String toString() {
        if (isTombstone()) {
            return "Entry[key=" + key + ", value=null]";
        }
        // A UTF-8 code point takes at most four bytes.
        int length = Math.min(value.length, 4 * PREVIEW_LENGTH);
        String text = new String(value, 0, length, StandardCharsets.UTF_8);
        if (length < value.length || text.codePointCount(0, text.length()) > PREVIEW_LENGTH) {
            text = text.substring(0, text.offsetByCodePoints(0, PREVIEW_LENGTH)) + "...";
        }
        return "Entry[key=" + key + ", value=\"" + text + "\"]";
    }
}
