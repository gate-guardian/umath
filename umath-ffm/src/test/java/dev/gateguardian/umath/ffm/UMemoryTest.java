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
    void shortSegmentRejectsBothByteOrdersBeforeWriting() {
        byte[] bytes = new byte[20];
        MemorySegment segment = MemorySegment.ofArray(bytes).asSlice(1, 16);
        assertThrows(IndexOutOfBoundsException.class, () -> UMemory.writeU128BE(segment, 1, U128.MAX));
        assertArrayEquals(new byte[20], bytes);
        assertThrows(IndexOutOfBoundsException.class, () -> UMemory.writeU128LE(segment, 1, U128.MAX));
        assertArrayEquals(new byte[20], bytes);
        assertThrows(IndexOutOfBoundsException.class, () -> UMemory.writeU128LE(segment, Long.MAX_VALUE, U128.MAX));
    }

    @Test
    void heapArraySegmentRoundTrip() {
        byte[] backing = new byte[24];
        MemorySegment seg = MemorySegment.ofArray(backing);
        U128 v = U128.fromBits(0xFEDCBA9876543210L, 0x0123456789ABCDEFL);
        UMemory.writeU128BE(seg, 3L, v);
        assertEquals(v, U128.readBE(backing, 3));
        assertEquals(v, UMemory.readU128BE(seg, 3L));

        UMemory.writeU128LE(seg, 5L, v);
        assertEquals(v, U128.readLE(backing, 5));
        assertEquals(v, UMemory.readU128LE(seg, 5L));
    }
}
