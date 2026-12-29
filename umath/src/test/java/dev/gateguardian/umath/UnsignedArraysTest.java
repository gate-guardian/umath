// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;

class UnsignedArraysTest {
    @Test
    void compareNullsAndSubranges() {
        assertEquals(0, UnsignedArrays.compare((byte[]) null, null));
        assertTrue(UnsignedArrays.compare(null, new byte[0]) < 0);
        assertTrue(UnsignedArrays.compare(new byte[0], null) > 0);

        byte[] b1 = {0x7F};
        byte[] b2 = {(byte) 0x80};
        assertTrue(UnsignedArrays.compare(b1, b2) < 0);
        assertTrue(UnsignedArrays.compare(new byte[] {1, 2}, new byte[] {1, 2, 0}) < 0);
        assertEquals(0, UnsignedArrays.compare(new byte[] {9, 1, 2}, 1, 3, new byte[] {1, 2, 9}, 0, 2));

        short[] s1 = {Short.MAX_VALUE};
        short[] s2 = {Short.MIN_VALUE};
        assertTrue(UnsignedArrays.compare(s1, s2) < 0);

        int[] i1 = {Integer.MAX_VALUE};
        int[] i2 = {Integer.MIN_VALUE};
        assertTrue(UnsignedArrays.compare(i1, i2) < 0);

        long[] l1 = {Long.MAX_VALUE};
        long[] l2 = {Long.MIN_VALUE};
        assertTrue(UnsignedArrays.compare(l1, l2) < 0);

        assertThrows(IllegalArgumentException.class, () -> UnsignedArrays.compare(b1, 1, 0, b2, 0, 1));
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> UnsignedArrays.compare(b1, -1, 1, b2, 0, 1));
    }

    @Test
    void binarySearchUsesUnsignedOrderAndAbsoluteInsertionPoints() {
        byte[] bytes = {-1, 0, Byte.MIN_VALUE, 1};
        short[] shorts = {-1, 0, Short.MIN_VALUE, 1};
        int[] ints = {-1, 0, Integer.MIN_VALUE, 1};
        long[] longs = {-1, 0, Long.MIN_VALUE, 1};
        UnsignedArrays.sort(bytes);
        UnsignedArrays.sort(shorts);
        UnsignedArrays.sort(ints);
        UnsignedArrays.sort(longs);

        assertEquals(2, UnsignedArrays.binarySearch(bytes, Byte.MIN_VALUE));
        assertEquals(2, UnsignedArrays.binarySearch(shorts, Short.MIN_VALUE));
        assertEquals(2, UnsignedArrays.binarySearch(ints, Integer.MIN_VALUE));
        assertEquals(2, UnsignedArrays.binarySearch(longs, Long.MIN_VALUE));
        assertEquals(-3, UnsignedArrays.binarySearch(bytes, 1, 3, Byte.MAX_VALUE));
        assertEquals(-4, UnsignedArrays.binarySearch(shorts, 1, 3, (short) -1));
        assertEquals(-2, UnsignedArrays.binarySearch(ints, 1, 4, 0));
        assertEquals(-3, UnsignedArrays.binarySearch(longs, 2, 2, Long.MIN_VALUE));
        assertEquals(-1, UnsignedArrays.binarySearch(new int[0], 1));
        assertEquals(3, UnsignedArrays.binarySearch(longs, 2, 4, -1L));
        assertThrows(IllegalArgumentException.class, () -> UnsignedArrays.binarySearch(ints, 2, 1, 0));
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> UnsignedArrays.binarySearch(ints, 0, 5, 0));
    }

    @Test
    void minMaxAndSortAllWidths() {
        byte[] bs = {(byte) 0xFF, 0, (byte) 0x80, 0x7F, 1};
        assertEquals(0, UnsignedArrays.min(bs));
        assertEquals((byte) 0xFF, UnsignedArrays.max(bs));
        UnsignedArrays.sort(bs);
        assertArrayEquals(new byte[] {0, 1, 0x7F, (byte) 0x80, (byte) 0xFF}, bs);
        assertThrows(NoSuchElementException.class, () -> UnsignedArrays.min(new byte[0]));
        assertThrows(NoSuchElementException.class, () -> UnsignedArrays.max(bs, 2, 2));

        short[] ss = {-1, 0, Short.MIN_VALUE, Short.MAX_VALUE, 1};
        assertEquals(0, UnsignedArrays.min(ss));
        assertEquals((short) -1, UnsignedArrays.max(ss));
        UnsignedArrays.sort(ss);
        assertArrayEquals(new short[] {0, 1, Short.MAX_VALUE, Short.MIN_VALUE, -1}, ss);

        int[] is = {-1, 0, Integer.MIN_VALUE, Integer.MAX_VALUE, 1};
        assertEquals(0, UnsignedArrays.min(is));
        assertEquals(-1, UnsignedArrays.max(is));
        UnsignedArrays.sort(is);
        assertArrayEquals(new int[] {0, 1, Integer.MAX_VALUE, Integer.MIN_VALUE, -1}, is);

        long[] ls = {-1L, 0L, Long.MIN_VALUE, Long.MAX_VALUE, 1L};
        assertEquals(0L, UnsignedArrays.min(ls));
        assertEquals(-1L, UnsignedArrays.max(ls));
        UnsignedArrays.sort(ls);
        assertArrayEquals(new long[] {0L, 1L, Long.MAX_VALUE, Long.MIN_VALUE, -1L}, ls);
    }
}
