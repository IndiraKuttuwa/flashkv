package com.sidhvik.flashkv.cache;

import java.util.HashMap;
import java.util.Map;

/**
 * Hand-rolled LRU cache: HashMap for O(1) lookup plus an intrusive doubly
 * linked list (with sentinel head/tail) for O(1) recency updates and
 * eviction. Serves as the engine's read cache so hot keys never touch the
 * memtable or disk.
 *
 * Not thread-safe on its own; the engine serializes access.
 */
public final class LRUCache<K, V> {

    private static final class Node<K, V> {
        K key;
        V value;
        Node<K, V> prev;
        Node<K, V> next;
    }

    private final int capacity;
    private final Map<K, Node<K, V>> map = new HashMap<>();
    private final Node<K, V> head = new Node<>();
    private final Node<K, V> tail = new Node<>();

    public LRUCache(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive: " + capacity);
        }
        this.capacity = capacity;
        head.next = tail;
        tail.prev = head;
    }

    public V get(K key) {
        Node<K, V> node = map.get(key);
        if (node == null) {
            return null;
        }
        moveToFront(node);
        return node.value;
    }

    public void put(K key, V value) {
        Node<K, V> node = map.get(key);
        if (node != null) {
            node.value = value;
            moveToFront(node);
            return;
        }
        node = new Node<>();
        node.key = key;
        node.value = value;
        map.put(key, node);
        insertAfterHead(node);
        if (map.size() > capacity) {
            Node<K, V> lru = tail.prev;
            unlink(lru);
            map.remove(lru.key);
        }
    }

    public void remove(K key) {
        Node<K, V> node = map.remove(key);
        if (node != null) {
            unlink(node);
        }
    }

    public int size() {
        return map.size();
    }

    private void moveToFront(Node<K, V> node) {
        unlink(node);
        insertAfterHead(node);
    }

    private void insertAfterHead(Node<K, V> node) {
        node.next = head.next;
        node.prev = head;
        head.next.prev = node;
        head.next = node;
    }

    private void unlink(Node<K, V> node) {
        node.prev.next = node.next;
        node.next.prev = node.prev;
    }
}
