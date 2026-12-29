// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath.ffm;

import dev.gateguardian.umath.U128;
import dev.gateguardian.umath.annotation.Unsigned;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.ByteOrder;
import java.util.Objects;

/**
 * Reads and writes unsigned integers at unaligned byte offsets in a {@link MemorySegment}.
 *
 * <p>Both 128-bit writes check the entire 16-byte range before writing the first limb.
 */
public final class UnsignedMemory {
    private static final ValueLayout.OfShort BE_U16 = ValueLayout.JAVA_SHORT_UNALIGNED.withOrder(ByteOrder.BIG_ENDIAN);
    private static final ValueLayout.OfShort LE_U16 =
            ValueLayout.JAVA_SHORT_UNALIGNED.withOrder(ByteOrder.LITTLE_ENDIAN);
    private static final ValueLayout.OfInt BE_U32 = ValueLayout.JAVA_INT_UNALIGNED.withOrder(ByteOrder.BIG_ENDIAN);
    private static final ValueLayout.OfInt LE_U32 = ValueLayout.JAVA_INT_UNALIGNED.withOrder(ByteOrder.LITTLE_ENDIAN);
    private static final ValueLayout.OfLong BE_U64 = ValueLayout.JAVA_LONG_UNALIGNED.withOrder(ByteOrder.BIG_ENDIAN);
    private static final ValueLayout.OfLong LE_U64 = ValueLayout.JAVA_LONG_UNALIGNED.withOrder(ByteOrder.LITTLE_ENDIAN);

    private UnsignedMemory() {}

    /** Reads an unsigned 8-bit integer (raw bits) from {@code segment} at {@code offset}. */
    public static @Unsigned byte readU8(MemorySegment segment, long offset) {
        return segment.get(ValueLayout.JAVA_BYTE, offset);
    }

    /** Writes an unsigned 8-bit integer (raw bits) to {@code segment} at {@code offset}. */
    public static void writeU8(MemorySegment segment, long offset, @Unsigned byte bits) {
        segment.set(ValueLayout.JAVA_BYTE, offset, bits);
    }

    /** Reads a big-endian unsigned 16-bit integer (raw bits) from {@code segment}. */
    public static @Unsigned short readU16BE(MemorySegment segment, long offset) {
        return segment.get(BE_U16, offset);
    }

    /** Reads a little-endian unsigned 16-bit integer (raw bits) from {@code segment}. */
    public static @Unsigned short readU16LE(MemorySegment segment, long offset) {
        return segment.get(LE_U16, offset);
    }

    /** Reads a big-endian unsigned 32-bit integer (raw bits) from {@code segment}. */
    public static @Unsigned int readU32BE(MemorySegment segment, long offset) {
        return segment.get(BE_U32, offset);
    }

    /** Reads a little-endian unsigned 32-bit integer (raw bits) from {@code segment}. */
    public static @Unsigned int readU32LE(MemorySegment segment, long offset) {
        return segment.get(LE_U32, offset);
    }

    /** Reads a big-endian unsigned 64-bit integer (raw bits) from {@code segment}. */
    public static @Unsigned long readU64BE(MemorySegment segment, long offset) {
        return segment.get(BE_U64, offset);
    }

    /** Reads a little-endian unsigned 64-bit integer (raw bits) from {@code segment}. */
    public static @Unsigned long readU64LE(MemorySegment segment, long offset) {
        return segment.get(LE_U64, offset);
    }

    /** Reads a big-endian unsigned 128-bit integer from {@code segment}. */
    public static U128 readU128BE(MemorySegment segment, long offset) {
        long hi = segment.get(BE_U64, offset);
        long lo = segment.get(BE_U64, offset + 8L);
        return U128.fromBits(hi, lo);
    }

    /** Reads a little-endian unsigned 128-bit integer from {@code segment}. */
    public static U128 readU128LE(MemorySegment segment, long offset) {
        long lo = segment.get(LE_U64, offset);
        long hi = segment.get(LE_U64, offset + 8L);
        return U128.fromBits(hi, lo);
    }

    /** Writes a big-endian unsigned 16-bit integer (raw bits) to {@code segment}. */
    public static void writeU16BE(MemorySegment segment, long offset, @Unsigned short bits) {
        segment.set(BE_U16, offset, bits);
    }

    /** Writes a little-endian unsigned 16-bit integer (raw bits) to {@code segment}. */
    public static void writeU16LE(MemorySegment segment, long offset, @Unsigned short bits) {
        segment.set(LE_U16, offset, bits);
    }

    /** Writes a big-endian unsigned 32-bit integer (raw bits) to {@code segment}. */
    public static void writeU32BE(MemorySegment segment, long offset, @Unsigned int bits) {
        segment.set(BE_U32, offset, bits);
    }

    /** Writes a little-endian unsigned 32-bit integer (raw bits) to {@code segment}. */
    public static void writeU32LE(MemorySegment segment, long offset, @Unsigned int bits) {
        segment.set(LE_U32, offset, bits);
    }

    /** Writes a big-endian unsigned 64-bit integer (raw bits) to {@code segment}. */
    public static void writeU64BE(MemorySegment segment, long offset, @Unsigned long bits) {
        segment.set(BE_U64, offset, bits);
    }

    /** Writes a little-endian unsigned 64-bit integer (raw bits) to {@code segment}. */
    public static void writeU64LE(MemorySegment segment, long offset, @Unsigned long bits) {
        segment.set(LE_U64, offset, bits);
    }

    /** Writes a big-endian unsigned 128-bit integer to {@code segment}. */
    public static void writeU128BE(MemorySegment segment, long offset, U128 value) {
        Objects.checkFromIndexSize(offset, U128.BYTES, segment.byteSize());
        segment.set(BE_U64, offset, value.hiBits());
        segment.set(BE_U64, offset + 8L, value.loBits());
    }

    /** Writes a little-endian unsigned 128-bit integer to {@code segment}. */
    public static void writeU128LE(MemorySegment segment, long offset, U128 value) {
        Objects.checkFromIndexSize(offset, U128.BYTES, segment.byteSize());
        segment.set(LE_U64, offset, value.loBits());
        segment.set(LE_U64, offset + 8L, value.hiBits());
    }
}
