package com.sidhvik.flashkv.test;

import com.sidhvik.flashkv.cache.LRUCache;

import static com.sidhvik.flashkv.test.Asserts.*;

public final class LRUCacheTest {

    public static void run() {
        evictsLeastRecentlyUsed();
        getRefreshesRecency();
        updateDoesNotGrow();
        removeWorks();
    }

    private static void evictsLeastRecentlyUsed() {
        LRUCache<String, Integer> cache = new LRUCache<>(3);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.put("c", 3);
        cache.put("d", 4); // evicts "a"
        assertNull(cache.get("a"), "a evicted");
        assertEquals(2, cache.get("b"), "b survives");
        assertEquals(3, cache.size(), "size capped at capacity");
    }

    private static void getRefreshesRecency() {
        LRUCache<String, Integer> cache = new LRUCache<>(3);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.put("c", 3);
        cache.get("a");     // refresh: "b" is now least recent
        cache.put("d", 4);  // evicts "b"
        assertEquals(1, cache.get("a"), "refreshed a survives");
        assertNull(cache.get("b"), "b evicted after refresh of a");
    }

    private static void updateDoesNotGrow() {
        LRUCache<String, Integer> cache = new LRUCache<>(2);
        cache.put("a", 1);
        cache.put("a", 10);
        cache.put("b", 2);
        assertEquals(2, cache.size(), "update reuses slot");
        assertEquals(10, cache.get("a"), "updated value read back");
    }

    private static void removeWorks() {
        LRUCache<String, Integer> cache = new LRUCache<>(2);
        cache.put("a", 1);
        cache.remove("a");
        assertNull(cache.get("a"), "removed key gone");
        assertEquals(0, cache.size(), "size back to zero");
    }

    private LRUCacheTest() {
    }
}
