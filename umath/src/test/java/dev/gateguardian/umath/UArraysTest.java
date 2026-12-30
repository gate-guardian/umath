// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.NoSuchElementException;
import java.util.Random;
import org.junit.jupiter.api.Test;

class UArraysTest {
    @Test
    void compareNullsAndSubranges() {
        assertEquals(0, UArrays.compare((byte[]) null, null));
        assertTrue(UArrays.compare(null, new byte[0]) < 0);
        assertTrue(UArrays.compare(new byte[0], null) > 0);

        byte[] b1 = {0x7F};
        byte[] b2 = {(byte) 0x80};
        assertTrue(UArrays.compare(b1, b2) < 0);
        assertTrue(UArrays.compare(new byte[] {1, 2}, new byte[] {1, 2, 0}) < 0);
        assertEquals(0, UArrays.compare(new byte[] {9, 1, 2}, 1, 3, new byte[] {1, 2, 9}, 0, 2));

        short[] s1 = {Short.MAX_VALUE};
        short[] s2 = {Short.MIN_VALUE};
        assertTrue(UArrays.compare(s1, s2) < 0);

        int[] i1 = {Integer.MAX_VALUE};
        int[] i2 = {Integer.MIN_VALUE};
        assertTrue(UArrays.compare(i1, i2) < 0);

        long[] l1 = {Long.MAX_VALUE};
        long[] l2 = {Long.MIN_VALUE};
        assertTrue(UArrays.compare(l1, l2) < 0);

        assertThrows(IllegalArgumentException.class, () -> UArrays.compare(b1, 1, 0, b2, 0, 1));
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> UArrays.compare(b1, -1, 1, b2, 0, 1));
    }

    @Test
    void binarySearchUsesUnsignedOrderAndAbsoluteInsertionPoints() {
        byte[] bytes = {-1, 0, Byte.MIN_VALUE, 1};
        short[] shorts = {-1, 0, Short.MIN_VALUE, 1};
        int[] ints = {-1, 0, Integer.MIN_VALUE, 1};
        long[] longs = {-1, 0, Long.MIN_VALUE, 1};
        UArrays.sort(bytes);
        UArrays.sort(shorts);
        UArrays.sort(ints);
        UArrays.sort(longs);

        assertEquals(2, UArrays.binarySearch(bytes, Byte.MIN_VALUE));
        assertEquals(2, UArrays.binarySearch(shorts, Short.MIN_VALUE));
        assertEquals(2, UArrays.binarySearch(ints, Integer.MIN_VALUE));
        assertEquals(2, UArrays.binarySearch(longs, Long.MIN_VALUE));
        assertEquals(-3, UArrays.binarySearch(bytes, 1, 3, Byte.MAX_VALUE));
        assertEquals(-4, UArrays.binarySearch(shorts, 1, 3, (short) -1));
        assertEquals(-2, UArrays.binarySearch(ints, 1, 4, 0));
        assertEquals(-3, UArrays.binarySearch(longs, 2, 2, Long.MIN_VALUE));
        assertEquals(-1, UArrays.binarySearch(new int[0], 1));
        assertEquals(3, UArrays.binarySearch(longs, 2, 4, -1L));
        assertThrows(IllegalArgumentException.class, () -> UArrays.binarySearch(ints, 2, 1, 0));
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> UArrays.binarySearch(ints, 0, 5, 0));
    }

    @Test
    void minMaxAndSortAllWidths() {
        byte[] bs = {(byte) 0xFF, 0, (byte) 0x80, 0x7F, 1};
        assertEquals(0, UArrays.min(bs));
        assertEquals((byte) 0xFF, UArrays.max(bs));
        UArrays.sort(bs);
        assertArrayEquals(new byte[] {0, 1, 0x7F, (byte) 0x80, (byte) 0xFF}, bs);
        assertThrows(NoSuchElementException.class, () -> UArrays.min(new byte[0]));
        assertThrows(NoSuchElementException.class, () -> UArrays.max(bs, 2, 2));

        short[] ss = {-1, 0, Short.MIN_VALUE, Short.MAX_VALUE, 1};
        assertEquals(0, UArrays.min(ss));
        assertEquals((short) -1, UArrays.max(ss));
        UArrays.sort(ss);
        assertArrayEquals(new short[] {0, 1, Short.MAX_VALUE, Short.MIN_VALUE, -1}, ss);

        int[] is = {-1, 0, Integer.MIN_VALUE, Integer.MAX_VALUE, 1};
        assertEquals(0, UArrays.min(is));
        assertEquals(-1, UArrays.max(is));
        UArrays.sort(is);
        assertArrayEquals(new int[] {0, 1, Integer.MAX_VALUE, Integer.MIN_VALUE, -1}, is);

        long[] ls = {-1L, 0L, Long.MIN_VALUE, Long.MAX_VALUE, 1L};
        assertEquals(0L, UArrays.min(ls));
        assertEquals(-1L, UArrays.max(ls));
        UArrays.sort(ls);
        assertArrayEquals(new long[] {0L, 1L, Long.MAX_VALUE, Long.MIN_VALUE, -1L}, ls);
    }

    @Test
    void sortCountingAndFallbackBoundaries() {
        Random rng = new Random(0x5017_0A11L);
        for (int len : new int[] {0, 1, 63, 64, 4096}) {
            byte[] actual = new byte[len + 2];
            actual[0] = (byte) 0xFE;
            actual[len + 1] = 0x03;
            byte[] expected = new byte[len];
            for (int i = 0; i < len; i++) {
                byte v = (byte) rng.nextInt(256);
                actual[i + 1] = v;
                expected[i] = v;
            }
            for (int i = 0; i < len; i++) {
                expected[i] ^= Byte.MIN_VALUE;
            }
            Arrays.sort(expected);
            for (int i = 0; i < len; i++) {
                expected[i] ^= Byte.MIN_VALUE;
            }
            UArrays.sort(actual, 1, len + 1);
            assertEquals((byte) 0xFE, actual[0]);
            assertEquals((byte) 0x03, actual[len + 1]);
            assertArrayEquals(expected, Arrays.copyOfRange(actual, 1, len + 1));
        }

        for (int len : new int[] {0, 1, 2047, 2048, 8192}) {
            short[] actual = new short[len + 2];
            actual[0] = (short) 0xFFFE;
            actual[len + 1] = 0x0003;
            short[] expected = new short[len];
            for (int i = 0; i < len; i++) {
                short v = (short) rng.nextInt(65_536);
                actual[i + 1] = v;
                expected[i] = v;
            }
            for (int i = 0; i < len; i++) {
                expected[i] ^= Short.MIN_VALUE;
            }
            Arrays.sort(expected);
            for (int i = 0; i < len; i++) {
                expected[i] ^= Short.MIN_VALUE;
            }
            UArrays.sort(actual, 1, len + 1);
            assertEquals((short) 0xFFFE, actual[0]);
            assertEquals((short) 0x0003, actual[len + 1]);
            assertArrayEquals(expected, Arrays.copyOfRange(actual, 1, len + 1));
        }
    }

    @Test
    void minMaxAndBinarySearchLargeRanges() {
        Random rng = new Random(0xB1A1_5E4CL);
        int n = 4096;
        byte[] bs = new byte[n];
        short[] ss = new short[n];
        int[] is = new int[n];
        long[] ls = new long[n];
        byte bMin = -1;
        byte bMax = 0;
        short sMin = -1;
        short sMax = 0;
        int iMin = -1;
        int iMax = 0;
        long lMin = -1L;
        long lMax = 0L;
        for (int i = 0; i < n; i++) {
            bs[i] = (byte) rng.nextInt();
            ss[i] = (short) rng.nextInt();
            is[i] = rng.nextInt();
            ls[i] = rng.nextLong();
            if (UMath.lt(bs[i], bMin)) bMin = bs[i];
            if (UMath.gt(bs[i], bMax)) bMax = bs[i];
            if (UMath.lt(ss[i], sMin)) sMin = ss[i];
            if (UMath.gt(ss[i], sMax)) sMax = ss[i];
            if (UMath.lt(is[i], iMin)) iMin = is[i];
            if (UMath.gt(is[i], iMax)) iMax = is[i];
            if (UMath.lt(ls[i], lMin)) lMin = ls[i];
            if (UMath.gt(ls[i], lMax)) lMax = ls[i];
        }
        assertEquals(bMin, UArrays.min(bs));
        assertEquals(bMax, UArrays.max(bs));
        assertEquals(sMin, UArrays.min(ss));
        assertEquals(sMax, UArrays.max(ss));
        assertEquals(iMin, UArrays.min(is));
        assertEquals(iMax, UArrays.max(is));
        assertEquals(lMin, UArrays.min(ls));
        assertEquals(lMax, UArrays.max(ls));

        UArrays.sort(bs);
        UArrays.sort(ss);
        UArrays.sort(is);
        UArrays.sort(ls);
        for (int i = 0; i < n; i += 31) {
            int bi = UArrays.binarySearch(bs, bs[i]);
            assertTrue(bi >= 0 && bs[bi] == bs[i]);
            int si = UArrays.binarySearch(ss, ss[i]);
            assertTrue(si >= 0 && ss[si] == ss[i]);
            int ii = UArrays.binarySearch(is, is[i]);
            assertTrue(ii >= 0 && is[ii] == is[i]);
            int li = UArrays.binarySearch(ls, ls[i]);
            assertTrue(li >= 0 && ls[li] == ls[i]);
        }

        // Single-element and duplicate edge cases
        assertEquals(0, UArrays.binarySearch(new byte[] {(byte) 0x80}, (byte) 0x80));
        assertEquals(-1, UArrays.binarySearch(new short[] {10}, (short) 9));
        assertEquals(-2, UArrays.binarySearch(new int[] {10}, Integer.MIN_VALUE));
        int dupIdx = UArrays.binarySearch(new long[] {1L, 5L, 5L, 5L, -1L}, 5L);
        assertTrue(dupIdx >= 1 && dupIdx <= 3);
    }
}
