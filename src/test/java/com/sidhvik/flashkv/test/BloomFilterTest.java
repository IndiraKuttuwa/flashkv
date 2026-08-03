package com.sidhvik.flashkv.test;

import com.sidhvik.flashkv.filter.BloomFilter;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static com.sidhvik.flashkv.test.Asserts.*;

public final class BloomFilterTest {

    public static void run() throws IOException {
        BloomFilter filter = new BloomFilter(10_000, 10);
        for (int i = 0; i < 10_000; i++) {
            filter.add(key("present", i));
        }

        // A bloom filter must NEVER produce a false negative.
        for (int i = 0; i < 10_000; i++) {
            assertTrue(filter.mightContain(key("present", i)), "false negative at " + i);
        }

        // False positives allowed but must stay near the theoretical ~1%.
        int falsePositives = 0;
        for (int i = 0; i < 10_000; i++) {
            if (filter.mightContain(key("absent", i))) {
                falsePositives++;
            }
        }
        assertTrue(falsePositives < 500, "false positive rate too high: " + falsePositives + "/10000");

        // Serialization roundtrip preserves every answer.
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        filter.serialize(new DataOutputStream(buffer));
        BloomFilter restored = BloomFilter.deserialize(
                new DataInputStream(new ByteArrayInputStream(buffer.toByteArray())));
        for (int i = 0; i < 10_000; i++) {
            assertEquals(filter.mightContain(key("present", i)),
                    restored.mightContain(key("present", i)), "roundtrip present " + i);
            assertEquals(filter.mightContain(key("absent", i)),
                    restored.mightContain(key("absent", i)), "roundtrip absent " + i);
        }
    }

    private static byte[] key(String prefix, int n) {
        return (prefix + ":" + n).getBytes(StandardCharsets.UTF_8);
    }

    private BloomFilterTest() {
    }
}
