// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

/** Java 9 through 17 arithmetic using {@link Math#multiplyHigh(long, long)}. */
final class U64Math {
    private U64Math() {}

    static long mulHigh(long x, long y) {
        long result = Math.multiplyHigh(x, y);
        result += y & (x >> 63);
        result += x & (y >> 63);
        return result;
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
