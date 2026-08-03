package com.sidhvik.flashkv.core;

/**
 * A single key-value entry. A null value marks a tombstone (deleted key).
 * Tombstones flow through the memtable, WAL and SSTables so that a delete
 * in a newer layer can shadow a live value in an older layer.
 */
public record Entry(String key, byte[] value) {

    public boolean isTombstone() {
        return value == null;
    }
}
