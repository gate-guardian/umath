// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath.ffm;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.gateguardian.umath.U128;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import org.junit.jupiter.api.Test;

class UMemoryTest {
    @Test
    void offHeapAlignedAndUnalignedRoundTrip() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment seg = arena.allocate(64);
            for (long off : new long[] {0L, 1L, 3L, 7L}) {
                UMemory.writeU8(seg, off, (byte) 0xFE);
                assertEquals((byte) 0xFE, UMemory.readU8(seg, off));

                UMemory.writeU16BE(seg, off + 1, (short) 0xABCD);
                assertEquals((short) 0xABCD, UMemory.readU16BE(seg, off + 1));
                assertEquals((short) 0xCDAB, UMemory.readU16LE(seg, off + 1));

                UMemory.writeU32LE(seg, off + 3, 0xDEADBEEF);
                assertEquals(0xDEADBEEF, UMemory.readU32LE(seg, off + 3));
                assertEquals(0xEFBEADDE, UMemory.readU32BE(seg, off + 3));

                UMemory.writeU64BE(seg, off + 7, 0x0102030405060708L);
                assertEquals(0x0102030405060708L, UMemory.readU64BE(seg, off + 7));
                assertEquals(0x0807060504030201L, UMemory.readU64LE(seg, off + 7));

                U128 v = U128.fromBits(0x1122334455667788L, 0x99AABBCCDDEEFF00L);
                UMemory.writeU128BE(seg, off + 15, v);
                assertEquals(v, UMemory.readU128BE(seg, off + 15));
                UMemory.writeU128LE(seg, off + 15, v);
                assertEquals(v, UMemory.readU128LE(seg, off + 15));
            }
            assertThrows(IndexOutOfBoundsException.class, () -> UMemory.readU128BE(seg, 49L));
        }
    }

    @Test
    void segmentRejectsBothByteOrdersBeforeWriting() {
        byte[] bytes = new byte[U128.BYTES + 2];
        MemorySegment segment = MemorySegment.ofArray(bytes).asSlice(1, U128.BYTES);
        byte[] original = bytes.clone();
        for (long offset : new long[] {-1L, 1L, Long.MAX_VALUE}) {
            assertThrows(IndexOutOfBoundsException.class, () -> UMemory.writeU128BE(segment, offset, U128.MAX));
            assertArrayEquals(original, bytes);
            assertThrows(IndexOutOfBoundsException.class, () -> UMemory.writeU128LE(segment, offset, U128.MAX));
            assertArrayEquals(original, bytes);
        }
    }

    @Test
    void unalignedHeapWritesEndExactlyAtTheSliceBoundary() {
        byte[] bytes = new byte[U128.BYTES + 4];
        MemorySegment slice = MemorySegment.ofArray(bytes).asSlice(1, U128.BYTES + 2);
        U128 value = U128.fromBits(0x0123456789ABCDEFL, 0xFEDCBA9876543210L);
        byte[] expected = bytes.clone();
        value.writeBE(expected, 3);
        UMemory.writeU128BE(slice, 2L, value);
        assertArrayEquals(expected, bytes);
        assertEquals(value, UMemory.readU128BE(slice, 2L));

        value.writeLE(expected, 3);
        UMemory.writeU128LE(slice, 2L, value);
        assertArrayEquals(expected, bytes);
        assertEquals(value, UMemory.readU128LE(slice, 2L));
    }
}
