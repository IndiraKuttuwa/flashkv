package com.sidhvik.flashkv.test;

import com.sidhvik.flashkv.core.Entry;
import com.sidhvik.flashkv.core.SearchResult;
import com.sidhvik.flashkv.sstable.SSTableReader;
import com.sidhvik.flashkv.sstable.SSTableWriter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static com.sidhvik.flashkv.test.Asserts.*;

public final class SSTableTest {

    private static final int ENTRIES = 5_000;

    public static void run() throws IOException {
        Path path = Files.createTempFile("flashkv-sstable", ".db");

        List<Entry> entries = new ArrayList<>();
        for (int i = 0; i < ENTRIES; i++) {
            // Every 100th key is a tombstone.
            byte[] value = i % 100 == 0 ? null : value(i);
            entries.add(new Entry(key(i), value));
        }
        SSTableWriter.write(path, entries.iterator(), ENTRIES);

        try (SSTableReader reader = SSTableReader.open(path, 1)) {
            assertEquals(ENTRIES, reader.entryCount(), "entry count in footer");

            // Point lookups across all three result kinds.
            SearchResult found = reader.get(key(1234));
            assertEquals(SearchResult.Kind.FOUND, found.kind(), "live key found");
            assertArrayEquals(value(1234), found.value(), "live key value");

            assertEquals(SearchResult.Kind.TOMBSTONE, reader.get(key(200)).kind(), "tombstone kind");
            assertEquals(SearchResult.Kind.NOT_FOUND, reader.get("zzz-absent").kind(), "absent key kind");
            assertEquals(SearchResult.Kind.NOT_FOUND, reader.get("aaa-absent").kind(),
                    "key below the first indexed key");

            // Full iteration preserves order and count.
            int seen = 0;
            String previous = null;
            try (SSTableReader.DataIterator it = reader.iterator()) {
                while (it.hasNext()) {
                    String current = it.next().key();
                    if (previous != null) {
                        assertTrue(previous.compareTo(current) < 0, "iterator sorted");
                    }
                    previous = current;
                    seen++;
                }
            }
            assertEquals(ENTRIES, seen, "iterator sees every entry");

            // Range iteration uses the sparse index to seek.
            int rangeCount = 0;
            try (SSTableReader.DataIterator it = reader.rangeIterator(key(1000), key(1099))) {
                while (it.hasNext()) {
                    Entry entry = it.next();
                    assertTrue(entry.key().compareTo(key(1000)) >= 0
                            && entry.key().compareTo(key(1099)) <= 0, "range bounds");
                    rangeCount++;
                }
            }
            assertEquals(100, rangeCount, "range [1000..1099] size");
        }
        Files.delete(path);
    }

    private static String key(int n) {
        return String.format("key-%08d", n);
    }

    private static byte[] value(int n) {
        return ("value-" + n).getBytes(StandardCharsets.UTF_8);
    }

    private SSTableTest() {
    }
}
