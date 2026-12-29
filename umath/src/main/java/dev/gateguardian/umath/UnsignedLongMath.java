// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

/** Primitive arithmetic for Java 8 through 17, including JDKs that divide via BigInteger. */
final class UnsignedLongMath {
    private UnsignedLongMath() {}

    static long multiplyHigh(long x, long y) {
        long xLow = x & 0xFFFF_FFFFL;
        long xHigh = x >>> 32;
        long yLow = y & 0xFFFF_FFFFL;
        long yHigh = y >>> 32;
        long cross = xLow * yHigh;
        long middle = xHigh * yLow + ((xLow * yLow) >>> 32) + (cross & 0xFFFF_FFFFL);
        return xHigh * yHigh + (cross >>> 32) + (middle >>> 32);
    }

    static long divide(long dividend, long divisor) {
        if (divisor < 0L) {
            return Long.compareUnsigned(dividend, divisor) < 0 ? 0L : 1L;
        }
        if (dividend >= 0L) {
            return dividend / divisor;
        }
        // Halving first gives the even part of the quotient. The remainder tells us its low bit.
        long even = ((dividend >>> 1) / divisor) << 1;
        long remainder = dividend - even * divisor;
        return Long.compareUnsigned(remainder, divisor) < 0 ? even : even + 1L;
    }

    static long remainder(long dividend, long divisor) {
        return dividend - divide(dividend, divisor) * divisor;
    }
}
