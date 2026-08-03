package com.sidhvik.flashkv.test;

import com.sidhvik.flashkv.core.Entry;
import com.sidhvik.flashkv.memtable.SkipListMemtable;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import static com.sidhvik.flashkv.test.Asserts.*;

public final class SkipListTest {

    public static void run() {
        insertShuffledThenIterateSorted();
        overwriteUpdatesInPlace();
        tombstoneIsDistinctFromAbsent();
        rangeIteratorHonorsBounds();
    }

    private static void insertShuffledThenIterateSorted() {
        SkipListMemtable memtable = new SkipListMemtable();
        List<Integer> numbers = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            numbers.add(i);
        }
        Collections.shuffle(numbers, new Random(7));
        for (int n : numbers) {
            memtable.put(key(n), value(n));
        }

        assertEquals(1000, memtable.count(), "count after 1000 inserts");
        for (int i = 0; i < 1000; i++) {
            Entry entry = memtable.get(key(i));
            assertNotNull(entry, "get " + key(i));
            assertArrayEquals(value(i), entry.value(), "value of " + key(i));
        }

        Iterator<Entry> it = memtable.iterator();
        String previous = null;
        int seen = 0;
        while (it.hasNext()) {
            String current = it.next().key();
            if (previous != null) {
                assertTrue(previous.compareTo(current) < 0, "iteration sorted: " + previous + " < " + current);
            }
            previous = current;
            seen++;
        }
        assertEquals(1000, seen, "iterator visits every entry");
    }

    private static void overwriteUpdatesInPlace() {
        SkipListMemtable memtable = new SkipListMemtable();
        memtable.put("k", value(1));
        memtable.put("k", value(2));
        assertEquals(1, memtable.count(), "overwrite must not grow count");
        assertArrayEquals(value(2), memtable.get("k").value(), "overwrite wins");
    }

    private static void tombstoneIsDistinctFromAbsent() {
        SkipListMemtable memtable = new SkipListMemtable();
        memtable.put("deleted", null);
        Entry tombstone = memtable.get("deleted");
        assertNotNull(tombstone, "tombstone entry exists");
        assertTrue(tombstone.isTombstone(), "tombstone flagged");
        assertNull(memtable.get("never-written"), "absent key returns null entry");
    }

    private static void rangeIteratorHonorsBounds() {
        SkipListMemtable memtable = new SkipListMemtable();
        for (int i = 0; i < 100; i++) {
            memtable.put(key(i), value(i));
        }
        Iterator<Entry> it = memtable.rangeIterator(key(10), key(19));
        int count = 0;
        while (it.hasNext()) {
            Entry entry = it.next();
            assertTrue(entry.key().compareTo(key(10)) >= 0 && entry.key().compareTo(key(19)) <= 0,
                    "range entry in bounds: " + entry.key());
            count++;
        }
        assertEquals(10, count, "range [10..19] size");
    }

    private static String key(int n) {
        return String.format("key-%05d", n);
    }

    private static byte[] value(int n) {
        return ("value-" + n).getBytes(StandardCharsets.UTF_8);
    }

    private SkipListTest() {
    }
}
