package com.sidhvik.flashkv.core;

import java.io.Closeable;
import java.io.IOException;
import java.util.List;

/** Public API of the storage engine. */
public interface KVStore extends Closeable {

    /** Insert or overwrite a key. */
    void put(String key, byte[] value) throws IOException;

    /** Point lookup. Returns null if the key is absent or deleted. */
    byte[] get(String key) throws IOException;

    /** Delete a key (writes a tombstone). */
    void delete(String key) throws IOException;

    /** Ordered range scan over [from, to], both bounds inclusive. */
    List<Entry> scan(String from, String to) throws IOException;
}
