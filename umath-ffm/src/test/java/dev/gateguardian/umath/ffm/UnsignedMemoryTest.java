// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath.ffm;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.gateguardian.umath.U128;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import org.junit.jupiter.api.Test;

class UnsignedMemoryTest {
    @Test
    void offHeapAlignedAndUnalignedRoundTrip() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment seg = arena.allocate(64);
            for (long off : new long[] {0L, 1L, 3L, 7L}) {
                UnsignedMemory.writeU8(seg, off, (byte) 0xFE);
                assertEquals((byte) 0xFE, UnsignedMemory.readU8(seg, off));

                UnsignedMemory.writeU16BE(seg, off + 1, (short) 0xABCD);
                assertEquals((short) 0xABCD, UnsignedMemory.readU16BE(seg, off + 1));
                assertEquals((short) 0xCDAB, UnsignedMemory.readU16LE(seg, off + 1));

                UnsignedMemory.writeU32LE(seg, off + 3, 0xDEADBEEF);
                assertEquals(0xDEADBEEF, UnsignedMemory.readU32LE(seg, off + 3));
                assertEquals(0xEFBEADDE, UnsignedMemory.readU32BE(seg, off + 3));

                UnsignedMemory.writeU64BE(seg, off + 7, 0x0102030405060708L);
                assertEquals(0x0102030405060708L, UnsignedMemory.readU64BE(seg, off + 7));
                assertEquals(0x0807060504030201L, UnsignedMemory.readU64LE(seg, off + 7));

                U128 v = U128.fromBits(0x1122334455667788L, 0x99AABBCCDDEEFF00L);
                UnsignedMemory.writeU128BE(seg, off + 15, v);
                assertEquals(v, UnsignedMemory.readU128BE(seg, off + 15));
                UnsignedMemory.writeU128LE(seg, off + 15, v);
                assertEquals(v, UnsignedMemory.readU128LE(seg, off + 15));
            }
            assertThrows(IndexOutOfBoundsException.class, () -> UnsignedMemory.readU128BE(seg, 49L));
        }
    }

    @Test
    void shortSegmentRejectsBothByteOrdersBeforeWriting() {
        byte[] bytes = new byte[20];
        MemorySegment segment = MemorySegment.ofArray(bytes).asSlice(1, 16);
        assertThrows(IndexOutOfBoundsException.class, () -> UnsignedMemory.writeU128BE(segment, 1, U128.MAX));
        assertArrayEquals(new byte[20], bytes);
        assertThrows(IndexOutOfBoundsException.class, () -> UnsignedMemory.writeU128LE(segment, 1, U128.MAX));
        assertArrayEquals(new byte[20], bytes);
        assertThrows(
                IndexOutOfBoundsException.class, () -> UnsignedMemory.writeU128LE(segment, Long.MAX_VALUE, U128.MAX));
    }

    @Test
    void heapArraySegmentRoundTrip() {
        byte[] backing = new byte[24];
        MemorySegment seg = MemorySegment.ofArray(backing);
        U128 v = U128.fromBits(0xFEDCBA9876543210L, 0x0123456789ABCDEFL);
        UnsignedMemory.writeU128BE(seg, 3L, v);
        assertEquals(v, U128.readBE(backing, 3));
        assertEquals(v, UnsignedMemory.readU128BE(seg, 3L));

        UnsignedMemory.writeU128LE(seg, 5L, v);
        assertEquals(v, U128.readLE(backing, 5));
        assertEquals(v, UnsignedMemory.readU128LE(seg, 5L));
    }
}
