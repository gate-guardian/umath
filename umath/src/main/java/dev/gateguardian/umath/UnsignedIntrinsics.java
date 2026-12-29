// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

import org.jspecify.annotations.Nullable;

/** Java 8 array access, unsigned comparison and range parsing. */
final class UnsignedIntrinsics {
    private UnsignedIntrinsics() {}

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
        UnsignedArrays.checkRange(a.length, aFrom, aTo);
        UnsignedArrays.checkRange(b.length, bFrom, bTo);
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
        UnsignedArrays.checkRange(a.length, aFrom, aTo);
        UnsignedArrays.checkRange(b.length, bFrom, bTo);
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
        UnsignedArrays.checkRange(a.length, aFrom, aTo);
        UnsignedArrays.checkRange(b.length, bFrom, bTo);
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
        UnsignedArrays.checkRange(a.length, aFrom, aTo);
        UnsignedArrays.checkRange(b.length, bFrom, bTo);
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

    static int parseUnsignedInt(CharSequence s, int begin, int end, int radix) {
        int i = UnsignedText.firstDigitIndex(s, begin, end, radix);
        long result = 0L;
        while (i < end) {
            result = result * radix + UnsignedText.parseDigit(s, i++, radix);
            if (result > 0xFFFF_FFFFL) {
                throw new NumberFormatException("Value exceeds unsigned int range");
            }
        }
        return (int) result;
    }

    static long parseUnsignedLong(CharSequence s, int begin, int end, int radix) {
        int i = UnsignedText.firstDigitIndex(s, begin, end, radix);
        long limit = UMath.div(-1L, radix);
        int lastDigit = (int) (-1L - limit * radix);
        long result = 0L;
        while (i < end) {
            int digit = UnsignedText.parseDigit(s, i++, radix);
            if (UMath.gt(result, limit) || (result == limit && digit > lastDigit)) {
                throw new NumberFormatException("Value exceeds unsigned long range");
            }
            result = result * radix + digit;
        }
        return result;
    }
}
