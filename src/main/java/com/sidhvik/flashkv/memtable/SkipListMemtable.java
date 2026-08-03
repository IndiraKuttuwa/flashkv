package com.sidhvik.flashkv.memtable;

import com.sidhvik.flashkv.core.Entry;

import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Random;

/**
 * Hand-rolled skip list used as the in-memory write buffer (memtable).
 *
 * A skip list keeps entries sorted with O(log n) expected insert and lookup,
 * which is exactly what an LSM memtable needs: writes must be fast, and the
 * flush to an SSTable must be able to stream entries in key order without a
 * separate sort. Each node gets a random tower height with P = 0.5, so level
 * i has ~n/2^i nodes and a search skips half the remaining distance per level
 * on average.
 *
 * Not thread-safe on its own; the engine serializes access.
 */
public final class SkipListMemtable {

    private static final int MAX_LEVEL = 16;
    private static final double P = 0.5;
    /** Rough per-node bookkeeping overhead used for flush-threshold accounting. */
    private static final int NODE_OVERHEAD_BYTES = 64;

    static final class Node {
        final String key;
        byte[] value;
        final Node[] next;

        Node(String key, byte[] value, int level) {
            this.key = key;
            this.value = value;
            this.next = new Node[level];
        }
    }

    private final Node head = new Node(null, null, MAX_LEVEL);
    private final Random random = new Random();
    private int level = 1;
    private int count = 0;
    private long sizeBytes = 0;

    /** Insert or overwrite. A null value records a tombstone. */
    public void put(String key, byte[] value) {
        Node[] update = new Node[MAX_LEVEL];
        Node x = head;
        for (int i = level - 1; i >= 0; i--) {
            while (x.next[i] != null && x.next[i].key.compareTo(key) < 0) {
                x = x.next[i];
            }
            update[i] = x;
        }

        Node existing = update[0].next[0];
        if (existing != null && existing.key.equals(key)) {
            sizeBytes += byteLength(value) - byteLength(existing.value);
            existing.value = value;
            return;
        }

        int newLevel = randomLevel();
        if (newLevel > level) {
            for (int i = level; i < newLevel; i++) {
                update[i] = head;
            }
            level = newLevel;
        }

        Node node = new Node(key, value, newLevel);
        for (int i = 0; i < newLevel; i++) {
            node.next[i] = update[i].next[i];
            update[i].next[i] = node;
        }
        count++;
        sizeBytes += key.getBytes(StandardCharsets.UTF_8).length + byteLength(value) + NODE_OVERHEAD_BYTES;
    }

    /**
     * Point lookup. Returns null when the key was never written; returns an
     * Entry with a null value when the key holds a tombstone.
     */
    public Entry get(String key) {
        Node x = head;
        for (int i = level - 1; i >= 0; i--) {
            while (x.next[i] != null && x.next[i].key.compareTo(key) < 0) {
                x = x.next[i];
            }
        }
        Node candidate = x.next[0];
        if (candidate != null && candidate.key.equals(key)) {
            return new Entry(candidate.key, candidate.value);
        }
        return null;
    }

    public int count() {
        return count;
    }

    public long sizeBytes() {
        return sizeBytes;
    }

    public boolean isEmpty() {
        return count == 0;
    }

    /** Ascending iterator over all entries, tombstones included. */
    public Iterator<Entry> iterator() {
        return nodeIterator(head.next[0], null);
    }

    /** Ascending iterator over entries with from <= key <= to, tombstones included. */
    public Iterator<Entry> rangeIterator(String from, String to) {
        Node x = head;
        for (int i = level - 1; i >= 0; i--) {
            while (x.next[i] != null && x.next[i].key.compareTo(from) < 0) {
                x = x.next[i];
            }
        }
        return nodeIterator(x.next[0], to);
    }

    private Iterator<Entry> nodeIterator(Node start, String inclusiveEnd) {
        return new Iterator<>() {
            private Node current = start;

            @Override
            public boolean hasNext() {
                return current != null && (inclusiveEnd == null || current.key.compareTo(inclusiveEnd) <= 0);
            }

            @Override
            public Entry next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }
                Entry entry = new Entry(current.key, current.value);
                current = current.next[0];
                return entry;
            }
        };
    }

    private int randomLevel() {
        int lvl = 1;
        while (lvl < MAX_LEVEL && random.nextDouble() < P) {
            lvl++;
        }
        return lvl;
    }

    private static int byteLength(byte[] value) {
        return value == null ? 0 : value.length;
    }
}
