// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

/** Java 8 baseline for unsigned 64-bit arithmetic using only primitive operations. */
final class U64Math {
    private U64Math() {}

    static long mulHigh(long x, long y) {
        long xLow = x & 0xFFFF_FFFFL;
        long xHigh = x >>> 32;
        long yLow = y & 0xFFFF_FFFFL;
        long yHigh = y >>> 32;
        long cross = xLow * yHigh;
        long middle = xHigh * yLow + ((xLow * yLow) >>> 32) + (cross & 0xFFFF_FFFFL);
        return xHigh * yHigh + (cross >>> 32) + (middle >>> 32);
    }

    static long div(long dividend, long divisor) {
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

    static long rem(long dividend, long divisor) {
        return dividend - div(dividend, divisor) * divisor;
    }
}
