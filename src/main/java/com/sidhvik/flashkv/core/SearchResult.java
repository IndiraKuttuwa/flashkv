package com.sidhvik.flashkv.core;

/**
 * Result of a point lookup against one layer of the store.
 *
 * A lookup must distinguish three cases, not two: the key may be present
 * with a value, present as a tombstone (deleted — stop searching older
 * layers), or simply absent from this layer (keep searching).
 */
public final class SearchResult {

    public enum Kind { FOUND, TOMBSTONE, NOT_FOUND }

    private static final SearchResult TOMBSTONE_RESULT = new SearchResult(Kind.TOMBSTONE, null);
    private static final SearchResult NOT_FOUND_RESULT = new SearchResult(Kind.NOT_FOUND, null);

    private final Kind kind;
    private final byte[] value;

    private SearchResult(Kind kind, byte[] value) {
        this.kind = kind;
        this.value = value;
    }

    public static SearchResult found(byte[] value) {
        return new SearchResult(Kind.FOUND, value);
    }

    public static SearchResult tombstone() {
        return TOMBSTONE_RESULT;
    }

    public static SearchResult notFound() {
        return NOT_FOUND_RESULT;
    }

    public Kind kind() {
        return kind;
    }

    public byte[] value() {
        return value;
    }
}
