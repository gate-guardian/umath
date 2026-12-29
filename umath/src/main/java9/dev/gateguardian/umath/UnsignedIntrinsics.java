// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.nio.ByteOrder;
import java.util.Arrays;
import org.jspecify.annotations.Nullable;

/** Java 9+ array views, unsigned comparison and range parsing. */
final class UnsignedIntrinsics {
    private static final VarHandle BE_U16 = MethodHandles.byteArrayViewVarHandle(short[].class, ByteOrder.BIG_ENDIAN);
    private static final VarHandle LE_U16 =
            MethodHandles.byteArrayViewVarHandle(short[].class, ByteOrder.LITTLE_ENDIAN);
    private static final VarHandle BE_U32 = MethodHandles.byteArrayViewVarHandle(int[].class, ByteOrder.BIG_ENDIAN);
    private static final VarHandle LE_U32 = MethodHandles.byteArrayViewVarHandle(int[].class, ByteOrder.LITTLE_ENDIAN);
    private static final VarHandle BE_U64 = MethodHandles.byteArrayViewVarHandle(long[].class, ByteOrder.BIG_ENDIAN);
    private static final VarHandle LE_U64 = MethodHandles.byteArrayViewVarHandle(long[].class, ByteOrder.LITTLE_ENDIAN);

    private UnsignedIntrinsics() {}

    static short readU16BE(byte[] buf, int off) {
        return (short) BE_U16.get(buf, off);
    }

    static short readU16LE(byte[] buf, int off) {
        return (short) LE_U16.get(buf, off);
    }

    static int readU32BE(byte[] buf, int off) {
        return (int) BE_U32.get(buf, off);
    }

    static int readU32LE(byte[] buf, int off) {
        return (int) LE_U32.get(buf, off);
    }

    static long readU64BE(byte[] buf, int off) {
        return (long) BE_U64.get(buf, off);
    }

    static long readU64LE(byte[] buf, int off) {
        return (long) LE_U64.get(buf, off);
    }

    static void writeU16BE(byte[] buf, int off, short v) {
        BE_U16.set(buf, off, v);
    }

    static void writeU16LE(byte[] buf, int off, short v) {
        LE_U16.set(buf, off, v);
    }

    static void writeU32BE(byte[] buf, int off, int v) {
        BE_U32.set(buf, off, v);
    }

    static void writeU32LE(byte[] buf, int off, int v) {
        LE_U32.set(buf, off, v);
    }

    static void writeU64BE(byte[] buf, int off, long v) {
        BE_U64.set(buf, off, v);
    }

    static void writeU64LE(byte[] buf, int off, long v) {
        LE_U64.set(buf, off, v);
    }

    static int compareUnsigned(byte @Nullable [] a, byte @Nullable [] b) {
        return Arrays.compareUnsigned(a, b);
    }

    static int compareUnsigned(byte[] a, int aFromIndex, int aToIndex, byte[] b, int bFromIndex, int bToIndex) {
        return Arrays.compareUnsigned(a, aFromIndex, aToIndex, b, bFromIndex, bToIndex);
    }

    static int compareUnsigned(short @Nullable [] a, short @Nullable [] b) {
        return Arrays.compareUnsigned(a, b);
    }

    static int compareUnsigned(short[] a, int aFromIndex, int aToIndex, short[] b, int bFromIndex, int bToIndex) {
        return Arrays.compareUnsigned(a, aFromIndex, aToIndex, b, bFromIndex, bToIndex);
    }

    static int compareUnsigned(int @Nullable [] a, int @Nullable [] b) {
        return Arrays.compareUnsigned(a, b);
    }

    static int compareUnsigned(int[] a, int aFromIndex, int aToIndex, int[] b, int bFromIndex, int bToIndex) {
        return Arrays.compareUnsigned(a, aFromIndex, aToIndex, b, bFromIndex, bToIndex);
    }

    static int compareUnsigned(long @Nullable [] a, long @Nullable [] b) {
        return Arrays.compareUnsigned(a, b);
    }

    static int compareUnsigned(long[] a, int aFromIndex, int aToIndex, long[] b, int bFromIndex, int bToIndex) {
        return Arrays.compareUnsigned(a, aFromIndex, aToIndex, b, bFromIndex, bToIndex);
    }

    static int parseUnsignedInt(CharSequence s, int beginIndex, int endIndex, int radix) {
        return Integer.parseUnsignedInt(s, beginIndex, endIndex, radix);
    }

    static long parseUnsignedLong(CharSequence s, int beginIndex, int endIndex, int radix) {
        return Long.parseUnsignedLong(s, beginIndex, endIndex, radix);
    }
}
