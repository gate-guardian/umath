// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

import java.nio.ByteOrder;
import org.jspecify.annotations.Nullable;

/** Java 8 array access and unsigned comparison. */
final class UIntrinsics {
    private static final boolean BIG_ENDIAN = ByteOrder.nativeOrder() == ByteOrder.BIG_ENDIAN;

    private UIntrinsics() {}

    static short readU16BE(byte[] buf, int off) {
        UMath.checkBounds(buf.length, off, 2);
        return (short) (((buf[off] & 0xFF) << 8) | (buf[off + 1] & 0xFF));
    }

    static short readU16LE(byte[] buf, int off) {
        UMath.checkBounds(buf.length, off, 2);
        return (short) ((buf[off] & 0xFF) | ((buf[off + 1] & 0xFF) << 8));
    }

    static int readU32BE(byte[] buf, int off) {
        UMath.checkBounds(buf.length, off, 4);
        return ((buf[off] & 0xFF) << 24)
                | ((buf[off + 1] & 0xFF) << 16)
                | ((buf[off + 2] & 0xFF) << 8)
                | (buf[off + 3] & 0xFF);
    }

    static int readU32LE(byte[] buf, int off) {
        UMath.checkBounds(buf.length, off, 4);
        return (buf[off] & 0xFF)
                | ((buf[off + 1] & 0xFF) << 8)
                | ((buf[off + 2] & 0xFF) << 16)
                | ((buf[off + 3] & 0xFF) << 24);
    }

    static long readU64BE(byte[] buf, int off) {
        UMath.checkBounds(buf.length, off, 8);
        return ((buf[off] & 0xFFL) << 56)
                | ((buf[off + 1] & 0xFFL) << 48)
                | ((buf[off + 2] & 0xFFL) << 40)
                | ((buf[off + 3] & 0xFFL) << 32)
                | ((buf[off + 4] & 0xFFL) << 24)
                | ((buf[off + 5] & 0xFFL) << 16)
                | ((buf[off + 6] & 0xFFL) << 8)
                | (buf[off + 7] & 0xFFL);
    }

    static long readU64LE(byte[] buf, int off) {
        UMath.checkBounds(buf.length, off, 8);
        return (buf[off] & 0xFFL)
                | ((buf[off + 1] & 0xFFL) << 8)
                | ((buf[off + 2] & 0xFFL) << 16)
                | ((buf[off + 3] & 0xFFL) << 24)
                | ((buf[off + 4] & 0xFFL) << 32)
                | ((buf[off + 5] & 0xFFL) << 40)
                | ((buf[off + 6] & 0xFFL) << 48)
                | ((buf[off + 7] & 0xFFL) << 56);
    }

    static void writeU16BE(byte[] buf, int off, short v) {
        UMath.checkBounds(buf.length, off, 2);
        buf[off] = (byte) (v >>> 8);
        buf[off + 1] = (byte) v;
    }

    static void writeU16LE(byte[] buf, int off, short v) {
        UMath.checkBounds(buf.length, off, 2);
        buf[off] = (byte) v;
        buf[off + 1] = (byte) (v >>> 8);
    }

    static void writeU32BE(byte[] buf, int off, int v) {
        UMath.checkBounds(buf.length, off, 4);
        buf[off] = (byte) (v >>> 24);
        buf[off + 1] = (byte) (v >>> 16);
        buf[off + 2] = (byte) (v >>> 8);
        buf[off + 3] = (byte) v;
    }

    static void writeU32LE(byte[] buf, int off, int v) {
        UMath.checkBounds(buf.length, off, 4);
        buf[off] = (byte) v;
        buf[off + 1] = (byte) (v >>> 8);
        buf[off + 2] = (byte) (v >>> 16);
        buf[off + 3] = (byte) (v >>> 24);
    }

    static void writeU64BE(byte[] buf, int off, long v) {
        UMath.checkBounds(buf.length, off, 8);
        buf[off] = (byte) (v >>> 56);
        buf[off + 1] = (byte) (v >>> 48);
        buf[off + 2] = (byte) (v >>> 40);
        buf[off + 3] = (byte) (v >>> 32);
        buf[off + 4] = (byte) (v >>> 24);
        buf[off + 5] = (byte) (v >>> 16);
        buf[off + 6] = (byte) (v >>> 8);
        buf[off + 7] = (byte) v;
    }

    static void writeU64LE(byte[] buf, int off, long v) {
        UMath.checkBounds(buf.length, off, 8);
        buf[off] = (byte) v;
        buf[off + 1] = (byte) (v >>> 8);
        buf[off + 2] = (byte) (v >>> 16);
        buf[off + 3] = (byte) (v >>> 24);
        buf[off + 4] = (byte) (v >>> 32);
        buf[off + 5] = (byte) (v >>> 40);
        buf[off + 6] = (byte) (v >>> 48);
        buf[off + 7] = (byte) (v >>> 56);
    }

    static void writeU16NE(byte[] buf, int off, short v) {
        if (BIG_ENDIAN) {
            writeU16BE(buf, off, v);
        } else {
            writeU16LE(buf, off, v);
        }
    }

    static void writeU32NE(byte[] buf, int off, int v) {
        if (BIG_ENDIAN) {
            writeU32BE(buf, off, v);
        } else {
            writeU32LE(buf, off, v);
        }
    }

    @SuppressWarnings("ReferenceEquality") // Fast path for identical array references, including two nulls.
    private static boolean sameArray(@Nullable Object a, @Nullable Object b) {
        return a == b;
    }

    static int compareUnsigned(byte @Nullable [] a, byte @Nullable [] b) {
        if (sameArray(a, b)) {
            return 0;
        }
        if (a == null) {
            return -1;
        }
        if (b == null) {
            return 1;
        }
        return compareUnsigned(a, 0, a.length, b, 0, b.length);
    }

    static int compareUnsigned(byte[] a, int aFrom, int aTo, byte[] b, int bFrom, int bTo) {
        UArrays.checkRange(a.length, aFrom, aTo);
        UArrays.checkRange(b.length, bFrom, bTo);
        int aLength = aTo - aFrom;
        int bLength = bTo - bFrom;
        int common = Math.min(aLength, bLength);
        int i = 0;
        while (i + 8 <= common) {
            long wordA = readU64BEUnchecked(a, aFrom + i);
            long wordB = readU64BEUnchecked(b, bFrom + i);
            if (wordA != wordB) {
                return Long.compareUnsigned(wordA, wordB);
            }
            i += 8;
        }
        while (i < common) {
            int comparison = UMath.compare(a[aFrom + i], b[bFrom + i]);
            if (comparison != 0) {
                return comparison;
            }
            i++;
        }
        return aLength - bLength;
    }

    private static long readU64BEUnchecked(byte[] buf, int off) {
        return ((buf[off] & 0xFFL) << 56)
                | ((buf[off + 1] & 0xFFL) << 48)
                | ((buf[off + 2] & 0xFFL) << 40)
                | ((buf[off + 3] & 0xFFL) << 32)
                | ((buf[off + 4] & 0xFFL) << 24)
                | ((buf[off + 5] & 0xFFL) << 16)
                | ((buf[off + 6] & 0xFFL) << 8)
                | (buf[off + 7] & 0xFFL);
    }

    static int compareUnsigned(short @Nullable [] a, short @Nullable [] b) {
        if (sameArray(a, b)) {
            return 0;
        }
        if (a == null) {
            return -1;
        }
        if (b == null) {
            return 1;
        }
        return compareUnsigned(a, 0, a.length, b, 0, b.length);
    }

    static int compareUnsigned(short[] a, int aFrom, int aTo, short[] b, int bFrom, int bTo) {
        UArrays.checkRange(a.length, aFrom, aTo);
        UArrays.checkRange(b.length, bFrom, bTo);
        int aLength = aTo - aFrom;
        int bLength = bTo - bFrom;
        int common = Math.min(aLength, bLength);
        for (int i = 0; i < common; i++) {
            int comparison = UMath.compare(a[aFrom + i], b[bFrom + i]);
            if (comparison != 0) {
                return comparison;
            }
        }
        return aLength - bLength;
    }

    static int compareUnsigned(int @Nullable [] a, int @Nullable [] b) {
        if (sameArray(a, b)) {
            return 0;
        }
        if (a == null) {
            return -1;
        }
        if (b == null) {
            return 1;
        }
        return compareUnsigned(a, 0, a.length, b, 0, b.length);
    }

    static int compareUnsigned(int[] a, int aFrom, int aTo, int[] b, int bFrom, int bTo) {
        UArrays.checkRange(a.length, aFrom, aTo);
        UArrays.checkRange(b.length, bFrom, bTo);
        int aLength = aTo - aFrom;
        int bLength = bTo - bFrom;
        int common = Math.min(aLength, bLength);
        for (int i = 0; i < common; i++) {
            int comparison = UMath.compare(a[aFrom + i], b[bFrom + i]);
            if (comparison != 0) {
                return comparison;
            }
        }
        return aLength - bLength;
    }

    static int compareUnsigned(long @Nullable [] a, long @Nullable [] b) {
        if (sameArray(a, b)) {
            return 0;
        }
        if (a == null) {
            return -1;
        }
        if (b == null) {
            return 1;
        }
        return compareUnsigned(a, 0, a.length, b, 0, b.length);
    }

    static int compareUnsigned(long[] a, int aFrom, int aTo, long[] b, int bFrom, int bTo) {
        UArrays.checkRange(a.length, aFrom, aTo);
        UArrays.checkRange(b.length, bFrom, bTo);
        int aLength = aTo - aFrom;
        int bLength = bTo - bFrom;
        int common = Math.min(aLength, bLength);
        for (int i = 0; i < common; i++) {
            int comparison = UMath.compare(a[aFrom + i], b[bFrom + i]);
            if (comparison != 0) {
                return comparison;
            }
        }
        return aLength - bLength;
    }
}
