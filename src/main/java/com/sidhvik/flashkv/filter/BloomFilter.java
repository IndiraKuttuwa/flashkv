package com.sidhvik.flashkv.filter;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Bloom filter over keys, one per SSTable.
 *
 * Answers "might this table contain the key?" in O(k) with zero false
 * negatives, letting a read skip the disk entirely for tables that cannot
 * hold the key. With 10 bits per key and k = 7 hash probes the false
 * positive rate is under 1%.
 *
 * Uses the Kirsch-Mitzenmacher optimization: instead of k independent hash
 * functions, two Murmur3 hashes h1 and h2 are combined as h1 + i * h2, which
 * preserves the asymptotic false-positive rate at a fraction of the cost.
 */
public final class BloomFilter {

    private static final int SEED_1 = 0x9747b28c;
    private static final int SEED_2 = 0x1b873593;

    private final long[] words;
    private final int numBits;
    private final int numHashes;

    public BloomFilter(int expectedEntries, int bitsPerKey) {
        int entries = Math.max(1, expectedEntries);
        long desiredBits = (long) entries * bitsPerKey;
        this.numBits = (int) Math.max(64, Math.min(Integer.MAX_VALUE - 64L, desiredBits));
        this.words = new long[(numBits + 63) / 64];
        // Optimal k = ln(2) * bits/key ≈ 0.69 * bitsPerKey.
        this.numHashes = Math.max(1, (int) Math.round(bitsPerKey * 0.69));
    }

    private BloomFilter(long[] words, int numBits, int numHashes) {
        this.words = words;
        this.numBits = numBits;
        this.numHashes = numHashes;
    }

    public void add(byte[] key) {
        long h1 = MurmurHash3.hash(key, SEED_1) & 0xffffffffL;
        long h2 = MurmurHash3.hash(key, SEED_2) & 0xffffffffL;
        for (int i = 0; i < numHashes; i++) {
            int bit = (int) ((h1 + i * h2) % numBits);
            words[bit >>> 6] |= 1L << (bit & 63);
        }
    }

    public boolean mightContain(byte[] key) {
        long h1 = MurmurHash3.hash(key, SEED_1) & 0xffffffffL;
        long h2 = MurmurHash3.hash(key, SEED_2) & 0xffffffffL;
        for (int i = 0; i < numHashes; i++) {
            int bit = (int) ((h1 + i * h2) % numBits);
            if ((words[bit >>> 6] & (1L << (bit & 63))) == 0) {
                return false;
            }
        }
        return true;
    }

    public void serialize(DataOutputStream out) throws IOException {
        out.writeInt(numBits);
        out.writeInt(numHashes);
        out.writeInt(words.length);
        for (long word : words) {
            out.writeLong(word);
        }
    }

    public static BloomFilter deserialize(DataInputStream in) throws IOException {
        int numBits = in.readInt();
        int numHashes = in.readInt();
        int wordCount = in.readInt();
        long[] words = new long[wordCount];
        for (int i = 0; i < wordCount; i++) {
            words[i] = in.readLong();
        }
        return new BloomFilter(words, numBits, numHashes);
    }
}
