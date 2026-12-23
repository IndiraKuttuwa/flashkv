package com.sidhvik.flashkv.test;

import com.sidhvik.flashkv.core.Entry;

import static com.sidhvik.flashkv.test.Asserts.*;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class EntryTest {

    public static void run() {
        comparesKeyAndBytes();
        distinguishesTombstones();
        previewsText();
    }

    private static void comparesKeyAndBytes() {
        Entry first = new Entry("k", new byte[]{1, 2});
        Entry second = new Entry("k", new byte[]{1, 2});
        assertEquals(first, second, "same bytes in different arrays");
        assertEquals(first.hashCode(), second.hashCode(), "equal entries have equal hashes");
        assertTrue(!first.equals(new Entry("other", first.value())), "different keys");
        assertTrue(!first.equals(new Entry("k", new byte[]{1, 3})), "different bytes");
    }

    private static void distinguishesTombstones() {
        Entry deleted = new Entry("k", null);
        assertEquals(deleted, new Entry("k", null), "same tombstone");
        assertTrue(!deleted.equals(new Entry("k", new byte[0])), "empty value is live");
        Entry literal = new Entry("k", "null".getBytes(UTF_8));
        assertTrue(!deleted.toString().equals(literal.toString()), "literal null is visible as text");
    }

    private static void previewsText() {
        String text = "é".repeat(63) + "🌱";
        Entry exact = new Entry("k", text.getBytes(UTF_8));
        Entry longer = new Entry("k", (text + "more").getBytes(UTF_8));
        assertEquals("Entry[key=k, value=\"" + text + "\"]", exact.toString(), "full UTF-8 value");
        assertEquals("Entry[key=k, value=\"" + text + "...\"]", longer.toString(), "shortened value");
    }
}
